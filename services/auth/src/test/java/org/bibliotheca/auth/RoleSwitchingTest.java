package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.users.v1.Events.RoleGranted;
import bibliotheca.users.v1.Events.RoleRevoked;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.auth.application.RoleGrants;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.Totp;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The account switcher: roles from users' events, and tokens for one tenant (ACC-10). */
class RoleSwitchingTest extends IntegrationTest {

  @Autowired RoleGrants roles;
  @Autowired JdbcTemplate jdbc;

  static final String PASSWORD = "librarian by day, reader by night";
  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired JwtDecoder decoder;
  @Autowired StandInAccountMessages mailbox;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void aReaderTokenHasNoTenantAndNoRoles() throws Exception {
    Jwt token = decoder.decode(access(json(signIn(account()))));

    assertThat(token.getClaimAsStringList("roles")).isEmpty();
    assertThat(token.hasClaim("tenant_id")).isFalse();
  }

  @Test
  void aStaffMemberSwitchesToTheirLibraryAndRefreshKeepsIt() throws Exception {
    Staff staff = staffWithTwoStep();
    UUID library = UUID.randomUUID();
    grant(staff.accountId, library, "librarian");
    grant(staff.accountId, library, "manager");
    awaitRoles(staff, 1);

    JsonNode roles = json(call("GET", "/v1/me/roles", staff.access, null));
    assertThat(roles.get("items").get(0).get("tenant_id").asString()).isEqualTo(library.toString());

    HttpResponse<String> switched = switchTo(staff.access, library);
    assertThat(switched.statusCode()).isEqualTo(200);
    Jwt token = decoder.decode(json(switched).get("access_token").asString());
    assertThat(token.getClaimAsString("tenant_id")).isEqualTo(library.toString());
    assertThat(token.getClaimAsStringList("roles")).containsExactly("librarian", "manager");

    Jwt refreshed = decoder.decode(access(refresh(staff.refresh)));
    assertThat(refreshed.getClaimAsString("tenant_id")).isEqualTo(library.toString());
    assertThat(
            seen(
                "audit.action.recorded.v1",
                bytes -> {
                  ActionRecorded e = parse(bytes);
                  return e.getAction().equals("auth.staff.signed-in")
                      && e.getActor().getAccountId().equals(staff.accountId.toString())
                      && e.getEnvelope().getTenantId().equals(library.toString());
                }))
        .isTrue();

    JsonNode back =
        json(call("PUT", "/v1/sessions/current/tenant", staff.access, "{\"tenant_id\":null}"));
    assertThat(decoder.decode(back.get("access_token").asString()).hasClaim("tenant_id")).isFalse();
  }

  @Test
  void aRevokedRoleLeavesTheNextToken() throws Exception {
    Staff staff = staffWithTwoStep();
    UUID school = UUID.randomUUID();
    UUID grant = grant(staff.accountId, school, "teacher");
    awaitRoles(staff, 1);
    assertThat(switchTo(staff.access, school).statusCode()).isEqualTo(200);
    String refreshToken = staff.refresh;

    revoke(grant, staff.accountId, school, "teacher");
    awaitRoles(staff, 0);

    Jwt next = decoder.decode(access(refresh(refreshToken)));
    assertThat(next.hasClaim("tenant_id")).as("back to reader").isFalse();
    assertThat(next.getClaimAsStringList("roles")).isEmpty();
  }

  /** The two events travel on separate topics, so either can arrive first. */
  @Test
  void aRoleThatArrivesAfterItsOwnEndIsNotHeld() throws Exception {
    Staff staff = staffWithTwoStep();
    UUID library = UUID.randomUUID();
    UUID ended = UUID.randomUUID();
    revoke(ended, staff.accountId, library, "manager");
    await()
        .atMost(Duration.ofSeconds(30))
        .until(() ->
            jdbc.queryForObject(
                    "select count(*) from role_grants where id = ?", Integer.class, ended)
                == 1);
    granted(ended, staff.accountId, library, "manager");
    grant(staff.accountId, library, "librarian");
    awaitRoles(staff, 1);

    assertThat(roles.rolesIn(staff.accountId, library)).containsExactly("librarian");

    UUID again = grant(staff.accountId, library, "manager");
    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> roles.rolesIn(staff.accountId, library).size() == 2);
    revoke(again, staff.accountId, library, "manager");
    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> roles.rolesIn(staff.accountId, library).size() == 1);
  }

  @Test
  void anAccountThatIsGoneGetsNoRole() {
    UUID gone = UUID.randomUUID();
    roles.grant(new RoleGrants.Grant(UUID.randomUUID(), gone, UUID.randomUUID(), "librarian"));

    assertThat(roles.all(gone)).isEmpty();
  }

  @Test
  void noRoleThereOrNoTwoStepIsRefused() throws Exception {
    String email = account();
    JsonNode tokens = json(signIn(email));
    UUID accountId = UUID.fromString(decoder.decode(access(tokens)).getSubject());
    UUID library = UUID.randomUUID();

    HttpResponse<String> none = switchTo(access(tokens), UUID.randomUUID());
    assertThat(none.statusCode()).isEqualTo(403);
    assertThat(json(none).get("code").asString()).isEqualTo("NO_ROLE_IN_TENANT");

    grant(accountId, library, "librarian");
    await()
        .atMost(Duration.ofSeconds(30))
        .until(
            () -> json(call("GET", "/v1/me/roles", access(tokens), null)).get("items").size() == 1);
    HttpResponse<String> noTwoStep = switchTo(access(tokens), library);
    assertThat(noTwoStep.statusCode()).isEqualTo(403);
    assertThat(json(noTwoStep).get("code").asString()).isEqualTo("TWO_STEP_REQUIRED");
  }

  @Test
  void staffEnterACodeAtEverySignInEvenOnARememberedDevice() throws Exception {
    Staff staff = staffWithTwoStep();
    CLOCK.advance(Duration.ofSeconds(60));
    JsonNode asReader = finish(staff);
    String device = asReader.get("device_token").asString();
    HttpResponse<String> skipped = signInOn(staff.email, device);
    assertThat(skipped.statusCode()).as("still only a reader").isEqualTo(201);

    UUID library = UUID.randomUUID();
    grant(staff.accountId, library, "librarian");
    awaitRoles(staff, 1);

    HttpResponse<String> switched = switchTo(access(json(skipped)), library);
    assertThat(switched.statusCode()).as("that sign-in had no code").isEqualTo(403);
    assertThat(json(switched).get("code").asString()).isEqualTo("TWO_STEP_REQUIRED");
    assertThat(signInOn(staff.email, device).statusCode()).isEqualTo(202);
    CLOCK.advance(Duration.ofSeconds(60));
    JsonNode asStaff = finish(staff);
    assertThat(asStaff.has("device_token")).as("staff devices are not remembered").isFalse();
    assertThat(switchTo(access(asStaff), library).statusCode()).isEqualTo(200);
  }

  @Test
  void needsAToken() throws Exception {
    assertThat(call("GET", "/v1/me/roles", null, null).statusCode()).isEqualTo(401);
    assertThat(
            call("PUT", "/v1/sessions/current/tenant", null, "{\"tenant_id\":null}").statusCode())
        .isEqualTo(401);
  }

  // Helpers

  private record Staff(
      UUID accountId, String access, String refresh, String email, byte[] secret) {}

  /** Signs in with a code, asking for the device to be remembered. */
  private JsonNode finish(Staff staff) throws Exception {
    return json(
        post(
            "/v1/sessions/two-step",
            "{\"challenge\":\""
                + json(signIn(staff.email)).get("challenge").asString()
                + "\",\"code\":\""
                + code(staff.secret)
                + "\",\"remember_device\":true}"));
  }

  private HttpResponse<String> signInOn(String email, String device) throws Exception {
    return post(
        "/v1/sessions",
        "{\"email\":\""
            + email
            + "\",\"password\":\""
            + PASSWORD
            + "\",\"device_token\":\""
            + device
            + "\"}");
  }

  /** An account with two-step sign-in on, signed in with it. */
  private Staff staffWithTwoStep() throws Exception {
    String email = account();
    String first = access(json(signIn(email)));
    byte[] secret =
        base32(
            json(call("POST", "/v1/mfa/totp", first, "{\"password\":\"" + PASSWORD + "\"}"))
                .get("secret")
                .asString());
    call("POST", "/v1/mfa/totp/confirmations", first, "{\"code\":\"" + code(secret) + "\"}");
    CLOCK.advance(Duration.ofSeconds(60));
    String challenge = json(signIn(email)).get("challenge").asString();
    JsonNode tokens =
        json(
            post(
                "/v1/sessions/two-step",
                "{\"challenge\":\"" + challenge + "\",\"code\":\"" + code(secret) + "\"}"));
    return new Staff(
        UUID.fromString(decoder.decode(access(tokens)).getSubject()),
        access(tokens),
        tokens.get("refresh_token").asString(),
        email,
        secret);
  }

  private void awaitRoles(Staff staff, int tenants) {
    await()
        .atMost(Duration.ofSeconds(30))
        .until(() ->
            json(call("GET", "/v1/me/roles", staff.access, null)).get("items").size() == tenants);
  }

  private static UUID grant(UUID account, UUID tenant, String role) {
    UUID id = UUID.randomUUID();
    granted(id, account, tenant, role);
    return id;
  }

  private static void granted(UUID id, UUID account, UUID tenant, String role) {
    publish(
        "users.role.granted.v1",
        account.toString(),
        RoleGranted.newBuilder()
            .setEnvelope(envelope())
            .setAccountId(account.toString())
            .setTenantId(tenant.toString())
            .setRole(role)
            .setGrantId(id.toString())
            .build()
            .toByteArray());
  }

  private static void revoke(UUID id, UUID account, UUID tenant, String role) {
    publish(
        "users.role.revoked.v1",
        account.toString(),
        RoleRevoked.newBuilder()
            .setEnvelope(envelope())
            .setAccountId(account.toString())
            .setTenantId(tenant.toString())
            .setRole(role)
            .setGrantId(id.toString())
            .build()
            .toByteArray());
  }

  private String account() throws Exception {
    String email = "staff." + UUID.randomUUID() + "@example.test";
    post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
    String link = mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow().link();
    post(
        "/v1/email-verifications",
        "{\"token\":\"" + link.substring(link.indexOf("#token=") + 7) + "\"}");
    return email;
  }

  private HttpResponse<String> signIn(String email) throws Exception {
    return post("/v1/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
  }

  private HttpResponse<String> switchTo(String access, UUID tenant) throws Exception {
    return call("PUT", "/v1/sessions/current/tenant", access, "{\"tenant_id\":\"" + tenant + "\"}");
  }

  private HttpResponse<String> refresh(String refreshToken) throws Exception {
    return post("/v1/tokens", "{\"refresh_token\":\"" + refreshToken + "\"}");
  }

  private HttpResponse<String> call(String method, String path, String token, String body)
      throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  private static Envelope envelope() {
    return Envelope.newBuilder()
        .setEventId(Ids.newId().toString())
        .setOccurredAt(Instant.now().toString())
        .setProducer("users")
        .build();
  }

  private static String code(byte[] secret) {
    return Totp.code(secret, Totp.step(CLOCK.instant()));
  }

  private static String access(HttpResponse<String> response) {
    return access(json(response));
  }

  private static String access(JsonNode tokens) {
    return tokens.get("access_token").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }

  private static byte[] base32(String text) {
    String alphabet = "ABCDEFGHIJKLMNOPQRSTUVWXYZ234567";
    java.io.ByteArrayOutputStream out = new java.io.ByteArrayOutputStream();
    int buffer = 0;
    int bits = 0;
    for (char c : text.toCharArray()) {
      buffer = (buffer << 5) | alphabet.indexOf(c);
      bits += 5;
      if (bits >= 8) {
        out.write((buffer >> (bits - 8)) & 0xff);
        bits -= 8;
      }
    }
    return out.toByteArray();
  }

  private static ActionRecorded parse(byte[] bytes) {
    try {
      return ActionRecorded.parseFrom(bytes);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}

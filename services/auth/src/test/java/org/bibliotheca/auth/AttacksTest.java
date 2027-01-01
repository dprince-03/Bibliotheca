package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.SecretToken;
import org.bibliotheca.auth.domain.Totp;
import org.bibliotheca.auth.infrastructure.CleanUp;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** What an attacker tried that once worked (security testing, 2027-01-01). Each must stay shut. */
class AttacksTest extends IntegrationTest {

  static final String PASSWORD = "a password only its owner knows";
  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired JdbcTemplate jdbc;
  @Autowired JwtDecoder decoder;
  @Autowired StandInAccountMessages mailbox;
  @Autowired CleanUp cleanUp;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void someoneWhoSignedUpWithYourAddressCannotKeepYouOut() throws Exception {
    String yours = unique();
    signUp(yours, "the attacker's own password");
    String attacker = access(signIn(yours, "the attacker's own password"));
    turnOnTwoStep(attacker, "the attacker's own password");

    post("/v1/password-reset-links", json("email", yours));
    reset(token(yours), PASSWORD);

    assertThat(signIn(yours, PASSWORD).statusCode()).as("no second step").isEqualTo(201);
  }

  @Test
  void aResetLeavesTwoStepOnForAnAddressItsOwnerHadVerified() throws Exception {
    String email = verified();
    turnOnTwoStep(access(signIn(email, PASSWORD)), PASSWORD);

    post("/v1/password-reset-links", json("email", email));
    reset(token(email), "another password, still mine");

    assertThat(signIn(email, "another password, still mine").statusCode()).isEqualTo(202);
  }

  @Test
  void wrongCodesLockTheAccountWhereverTheyAreEntered() throws Exception {
    String email = verified();
    String token = access(signIn(email, PASSWORD));
    byte[] secret = turnOnTwoStep(token, PASSWORD);
    CLOCK.advance(Duration.ofSeconds(60));

    for (int i = 0; i < 4; i++) {
      assertThat(code(twoStep(challenge(email), "00000" + i))).isEqualTo("MFA_CODE_INVALID");
    }
    for (int i = 0; i < 3; i++) {
      assertThat(code(call("POST", "/v1/mfa/totp/removals", token, json("code", "00000" + i))))
          .isEqualTo("MFA_CODE_INVALID");
      assertThat(code(call("POST", "/v1/mfa/backup-codes", token, json("code", "00000" + i))))
          .isEqualTo("MFA_CODE_INVALID");
    }

    String right = now(secret);
    HttpResponse<String> signIn = twoStep(challenge(email), right);
    assertThat(signIn.statusCode()).isEqualTo(429);
    assertThat(code(signIn)).isEqualTo("MFA_LOCKED");
    assertThat(signIn.headers().firstValueAsLong("Retry-After").orElseThrow()).isBetween(1L, 900L);
    HttpResponse<String> removal =
        call("POST", "/v1/mfa/totp/removals", token, json("code", right));
    assertThat(code(removal)).isEqualTo("MFA_LOCKED");
    assertThat(removal.headers().firstValue("Retry-After")).isPresent();

    CLOCK.advance(Duration.ofMinutes(16));
    assertThat(twoStep(challenge(email), now(secret)).statusCode()).isEqualTo(201);
  }

  @Test
  void aStolenAccessTokenCannotSetTwoStepUp() throws Exception {
    String token = access(signIn(verified(), PASSWORD));

    assertThat(call("POST", "/v1/mfa/totp", token, null).statusCode()).isEqualTo(400);
    assertThat(code(call("POST", "/v1/mfa/totp", token, "{}"))).isEqualTo("PASSWORD_WRONG");
    for (int i = 0; i < 9; i++) {
      assertThat(code(call("POST", "/v1/mfa/totp", token, json("password", "a guess " + i))))
          .isEqualTo("PASSWORD_WRONG");
    }
    HttpResponse<String> locked = call("POST", "/v1/mfa/totp", token, json("password", PASSWORD));
    assertThat(locked.statusCode()).as("no endless guessing").isEqualTo(429);
    assertThat(locked.headers().firstValue("Retry-After")).isPresent();
  }

  @Test
  void oneRefreshTokenUsedManyTimesAtOnceWorksOnceAtMost() throws Exception {
    String refresh = body(signIn(verified(), PASSWORD)).get("refresh_token").asString();

    List<Integer> answers =
        atOnce(10, () -> post("/v1/tokens", json("refresh_token", refresh)).statusCode());

    assertThat(answers.stream().filter(s -> s == 200).count()).isEqualTo(1);
    assertThat(answers).allMatch(s -> s == 200 || s == 401);
  }

  @Test
  void noSignInWithTheOldPasswordOutlivesAReset() throws Exception {
    for (int round = 0; round < 8; round++) {
      String email = verified();
      post("/v1/password-reset-links", json("email", email));
      String link = token(email);
      List<HttpResponse<String>> signIns;
      try (ExecutorService other = Executors.newSingleThreadExecutor()) {
        int pause = 5 * round;
        Future<?> reset =
            other.submit(() -> {
              Thread.sleep(pause);
              reset(link, "a password only the owner knows");
              return null;
            });
        signIns = atOnce(4, () -> signIn(email, PASSWORD));
        reset.get();
      }
      for (HttpResponse<String> r : signIns) {
        if (r.statusCode() == 201) {
          String refresh = body(r).get("refresh_token").asString();
          assertThat(post("/v1/tokens", json("refresh_token", refresh)).statusCode())
              .as("a session from the old password, after the reset")
              .isEqualTo(401);
        }
      }
    }
  }

  @Test
  void rightSignInsAtTheSameMomentAfterAFailureAllWork() throws Exception {
    String email = verified();
    signIn(email, "a typing mistake");

    assertThat(atOnce(6, () -> signIn(email, PASSWORD).statusCode())).containsOnly(201);
  }

  @Test
  void turningTwoStepOffEndsStaffRoles() throws Exception {
    String email = verified();
    String reader = access(signIn(email, PASSWORD));
    byte[] secret = turnOnTwoStep(reader, PASSWORD);
    CLOCK.advance(Duration.ofSeconds(60));
    JsonNode staff = body(twoStep(challenge(email), now(secret)));
    String access = staff.get("access_token").asString();
    UUID tenant = UUID.randomUUID();
    jdbc.update(
        "insert into role_grants (id, account_id, tenant_id, role) values (gen_random_uuid(), ?, ?, 'librarian')",
        UUID.fromString(decoder.decode(access).getSubject()),
        tenant);
    assertThat(switchTo(access, tenant).statusCode()).isEqualTo(200);

    CLOCK.advance(Duration.ofSeconds(60));
    assertThat(
            call("POST", "/v1/mfa/totp/removals", access, json("code", now(secret))).statusCode())
        .isEqualTo(204);

    String next = json("refresh_token", staff.get("refresh_token").asString());
    Jwt refreshed = decoder.decode(access(post("/v1/tokens", next)));
    assertThat(refreshed.getClaimAsStringList("roles")).isEmpty();
    assertThat(refreshed.getClaimAsStringList("amr")).doesNotContain("mfa");
    assertThat(code(switchTo(access, tenant))).isEqualTo("TWO_STEP_REQUIRED");
  }

  @Test
  void nobodyCanFloodAMailboxAndTheLastLinkKeepsWorking() throws Exception {
    String email = verified();
    String last = null;
    for (int i = 0; i < 3; i++) {
      post("/v1/password-reset-links", json("email", email));
      assertThat(token(email)).as("a new link").isNotEqualTo(last);
      last = token(email);
    }

    assertThat(post("/v1/password-reset-links", json("email", email)).statusCode())
        .as("the answer does not change")
        .isEqualTo(202);
    assertThat(token(email)).as("nothing sent").isEqualTo(last);
    reset(last, "a new password from the last link");

    CLOCK.advance(Duration.ofMinutes(31));
    post("/v1/password-reset-links", json("email", email));
    assertThat(token(email)).as("allowed again").isNotEqualTo(last);
  }

  @Test
  void askingToSignUpOrVerifyAgainAndAgainIsLimitedToo() throws Exception {
    String email = unique();
    signUp(email, PASSWORD);
    for (int i = 0; i < 5; i++) {
      post("/v1/email-verification-links", json("email", email));
    }
    for (int i = 0; i < 5; i++) {
      signUp(email, PASSWORD);
    }

    assertThat(
            jdbc.queryForList(
                "select m.type || ' ' || m.sent from message_counts m join credentials c"
                    + " using (account_id) where c.email = ? order by 1",
                String.class,
                email))
        .as("one past the limit means no more were sent")
        .containsExactly("already_registered 4", "verify_email 4");
  }

  @Test
  void textThatIsNotTextIsRefusedNotAnError() throws Exception {
    for (String email :
        List.of("a\\u0000b@example.test", "a@exa\\u0000mple.test", "\\ud800@x.test")) {
      String body = "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}";
      assertThat(code(post("/v1/accounts", body))).isEqualTo("EMAIL_INVALID");
      assertThat(code(post("/v1/sessions", body))).isEqualTo("SIGN_IN_FAILED");
      assertThat(post("/v1/password-reset-links", body).statusCode()).isEqualTo(202);
    }
    String halves =
        "{\"email\":\"" + unique() + "\",\"password\":\"" + "\\ud800".repeat(12) + "\"}";
    assertThat(code(post("/v1/sessions", halves))).isEqualTo("SIGN_IN_FAILED");
  }

  @Test
  void rowsAnyoneCanAddAreRemovedOnceTheyDecideNothing() throws Exception {
    String email = unique();
    signIn(email, "no such account");
    byte[] key = SecretToken.hash(email);

    cleanUp.run();
    assertThat(failures(key)).as("still counts").isEqualTo(1);
    CLOCK.advance(Duration.ofMinutes(16));
    cleanUp.run();
    assertThat(failures(key)).isZero();
  }

  // Helpers

  private int failures(byte[] key) {
    return jdbc.queryForObject(
        "select count(*)::int from sign_in_failures where address_hash = ?", Integer.class, key);
  }

  private static <T> List<T> atOnce(int times, Callable<T> call) throws Exception {
    try (ExecutorService pool = Executors.newFixedThreadPool(times)) {
      List<T> results = new ArrayList<>();
      for (Future<T> f : pool.invokeAll(java.util.Collections.nCopies(times, call))) {
        results.add(f.get());
      }
      return results;
    }
  }

  private static String unique() {
    return "attacked." + UUID.randomUUID() + "@example.test";
  }

  private void signUp(String email, String password) throws Exception {
    post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
  }

  private String verified() throws Exception {
    String email = unique();
    signUp(email, PASSWORD);
    post("/v1/email-verifications", json("token", token(email)));
    return email;
  }

  private void reset(String token, String password) throws Exception {
    assertThat(
            post(
                    "/v1/password-resets",
                    "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}")
                .statusCode())
        .isEqualTo(204);
  }

  /** The token in the last link sent to the address. */
  private String token(String email) {
    String link = mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow().link();
    return link.substring(link.indexOf("#token=") + 7);
  }

  private HttpResponse<String> signIn(String email, String password) throws Exception {
    return post("/v1/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
  }

  private String challenge(String email) throws Exception {
    return body(signIn(email, PASSWORD)).get("challenge").asString();
  }

  private HttpResponse<String> twoStep(String challenge, String code) throws Exception {
    return post(
        "/v1/sessions/two-step", "{\"challenge\":\"" + challenge + "\",\"code\":\"" + code + "\"}");
  }

  private HttpResponse<String> switchTo(String access, UUID tenant) throws Exception {
    return call("PUT", "/v1/sessions/current/tenant", access, json("tenant_id", tenant.toString()));
  }

  private byte[] turnOnTwoStep(String access, String password) throws Exception {
    byte[] secret =
        TwoStepTest.base32(
            body(call("POST", "/v1/mfa/totp", access, json("password", password)))
                .get("secret")
                .asString());
    assertThat(
            call("POST", "/v1/mfa/totp/confirmations", access, json("code", now(secret)))
                .statusCode())
        .isEqualTo(200);
    return secret;
  }

  private HttpResponse<String> call(String method, String path, String token, String body)
      throws Exception {
    return http.send(
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + token)
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private static String now(byte[] secret) {
    return Totp.code(secret, Totp.step(CLOCK.instant()));
  }

  private static String json(String field, String value) {
    return "{\"" + field + "\":\"" + value + "\"}";
  }

  private static String access(HttpResponse<String> response) {
    return body(response).get("access_token").asString();
  }

  private static String code(HttpResponse<String> response) {
    return body(response).get("code").asString();
  }

  private static JsonNode body(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }
}

package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.auth.v1.Events.SessionStarted;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.users.v1.Events.AccountDeleted;
import bibliotheca.users.v1.Events.AccountSuspended;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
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

/** Sign-in, refresh, sign-out, throttling, and suspended and deleted accounts (ACC-06, ACC-12). */
class SessionsTest extends IntegrationTest {

  static final String PASSWORD = "a long and memorable passphrase";
  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired JdbcTemplate jdbc;
  @Autowired JwtDecoder decoder;
  @Autowired StandInAccountMessages mailbox;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void signingInGivesAShortAccessTokenAndARefreshToken() throws Exception {
    String email = verifiedAccount();
    UUID account = account(email);

    HttpResponse<String> response = signIn(email, PASSWORD);

    assertThat(response.statusCode()).isEqualTo(201);
    assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
    JsonNode body = JSON.readTree(response.body());
    String sessionId = body.get("session_id").asString();
    assertThat(response.headers().firstValue("Location")).hasValue("/v1/sessions/" + sessionId);
    assertThat(body.get("token_type").asString()).isEqualTo("Bearer");
    assertThat(body.get("expires_in").asLong()).isEqualTo(600);
    assertThat(body.get("refresh_token").asString()).hasSize(43);

    Jwt jwt = decoder.decode(body.get("access_token").asString());
    assertThat(jwt.getSubject()).isEqualTo(account.toString());
    assertThat(jwt.getClaimAsString("sid")).isEqualTo(sessionId);
    assertThat(jwt.getClaimAsBoolean("email_verified")).isTrue();
    assertThat(jwt.getClaimAsStringList("amr")).containsExactly("pwd");
    assertThat(jwt.getAudience()).containsExactly("test-audience");
    assertThat(Duration.between(jwt.getIssuedAt(), jwt.getExpiresAt()))
        .isEqualTo(Duration.ofMinutes(10));

    assertThat(
            seen("auth.session.started.v1", bytes -> parse(bytes).getSessionId().equals(sessionId)))
        .isTrue();
  }

  @Test
  void anUnverifiedAddressCanSignInButItsTokenSaysSo() throws Exception {
    String email = unique();
    signUp(email);

    JsonNode body = JSON.readTree(signIn(email, PASSWORD).body());

    assertThat(
            decoder.decode(body.get("access_token").asString()).getClaimAsBoolean("email_verified"))
        .isFalse();
  }

  @Test
  void aWrongPasswordAndAnUnknownAddressLookTheSame() throws Exception {
    String email = verifiedAccount();

    HttpResponse<String> wrong = signIn(email, "not the password at all");
    HttpResponse<String> unknown = signIn(unique(), PASSWORD);

    assertThat(wrong.statusCode()).isEqualTo(401);
    assertThat(unknown.statusCode()).isEqualTo(401);
    assertThat(code(wrong)).isEqualTo("SIGN_IN_FAILED");
    assertThat(code(unknown)).isEqualTo("SIGN_IN_FAILED");
  }

  @Test
  void tenFailuresLockTheAddressEvenAgainstTheRightPassword() throws Exception {
    String email = verifiedAccount();
    for (int i = 0; i < 10; i++) {
      assertThat(signIn(email, "wrong guess number " + i).statusCode()).isEqualTo(401);
    }

    HttpResponse<String> locked = signIn(email, PASSWORD);

    assertThat(locked.statusCode()).isEqualTo(429);
    assertThat(code(locked)).isEqualTo("SIGN_IN_LOCKED");
    assertThat(Long.parseLong(locked.headers().firstValue("Retry-After").orElseThrow()))
        .isBetween(800L, 900L);
    assertThat(lastMessage(email).type()).isEqualTo("sign_in_locked");

    CLOCK.advance(Duration.ofMinutes(16));
    assertThat(signIn(email, PASSWORD).statusCode()).isEqualTo(201);
  }

  @Test
  void anAddressWithNoAccountLocksToo() throws Exception {
    String nobody = unique();
    for (int i = 0; i < 10; i++) {
      signIn(nobody, "guess " + i + " is wrong");
    }

    assertThat(signIn(nobody, PASSWORD).statusCode()).isEqualTo(429);
  }

  @Test
  void aRefreshTokenWorksOnceAndASecondUseEndsTheSession() throws Exception {
    JsonNode first = JSON.readTree(signIn(verifiedAccount(), PASSWORD).body());
    String r1 = first.get("refresh_token").asString();

    HttpResponse<String> refreshed = refresh(r1);
    assertThat(refreshed.statusCode()).isEqualTo(200);
    JsonNode second = JSON.readTree(refreshed.body());
    String r2 = second.get("refresh_token").asString();
    assertThat(r2).isNotEqualTo(r1);
    assertThat(second.get("session_id").asString()).isEqualTo(first.get("session_id").asString());
    decoder.decode(second.get("access_token").asString());

    HttpResponse<String> reused = refresh(r1);
    assertThat(reused.statusCode()).isEqualTo(401);
    assertThat(code(reused)).isEqualTo("REFRESH_TOKEN_INVALID");
    assertThat(refresh(r2).statusCode()).as("the whole session ended").isEqualTo(401);
    assertThat(endReason(first.get("session_id").asString())).isEqualTo("refresh_reused");
  }

  @Test
  void signingOutEndsTheSession() throws Exception {
    JsonNode tokens = JSON.readTree(signIn(verifiedAccount(), PASSWORD).body());

    assertThat(delete("/v1/sessions/current", null).statusCode()).isEqualTo(401);
    assertThat(delete("/v1/sessions/current", tokens.get("access_token").asString()).statusCode())
        .isEqualTo(204);

    assertThat(refresh(tokens.get("refresh_token").asString()).statusCode()).isEqualTo(401);
    assertThat(endReason(tokens.get("session_id").asString())).isEqualTo("signed_out");
  }

  @Test
  void aSessionEndsAfterThirtyIdleDaysOrNinetyDaysInAll() throws Exception {
    String email = verifiedAccount();
    String idle = JSON.readTree(signIn(email, PASSWORD).body()).get("refresh_token").asString();
    String busy = JSON.readTree(signIn(email, PASSWORD).body()).get("refresh_token").asString();

    for (int day = 20; day <= 80; day += 20) {
      CLOCK.advance(Duration.ofDays(20));
      HttpResponse<String> refreshed = refresh(busy);
      assertThat(refreshed.statusCode()).as("day %d", day).isEqualTo(200);
      busy = JSON.readTree(refreshed.body()).get("refresh_token").asString();
    }
    assertThat(refresh(idle).statusCode()).as("idle since day 0").isEqualTo(401);

    CLOCK.advance(Duration.ofDays(11)); // day 91
    assertThat(refresh(busy).statusCode()).as("past 90 days").isEqualTo(401);
  }

  @Test
  void aSuspendedAccountIsSignedOutAndCannotSignIn() throws Exception {
    String email = verifiedAccount();
    UUID account = account(email);
    String refreshToken =
        JSON.readTree(signIn(email, PASSWORD).body()).get("refresh_token").asString();

    publish(
        "users.account.suspended.v1",
        account.toString(),
        AccountSuspended.newBuilder()
            .setEnvelope(envelope())
            .setAccountId(account.toString())
            .build()
            .toByteArray());

    await().atMost(Duration.ofSeconds(30)).until(() -> refresh(refreshToken).statusCode() == 401);
    HttpResponse<String> signIn = signIn(email, PASSWORD);
    assertThat(signIn.statusCode()).isEqualTo(403);
    assertThat(code(signIn)).isEqualTo("ACCOUNT_SUSPENDED");
  }

  @Test
  void aDeletedAccountCannotSignInAndItsAddressCanSignUpAgain() throws Exception {
    String email = verifiedAccount();
    UUID account = account(email);
    signIn(email, PASSWORD);

    publish(
        "users.account.deleted.v1",
        account.toString(),
        AccountDeleted.newBuilder()
            .setEnvelope(envelope())
            .setAccountId(account.toString())
            .build()
            .toByteArray());

    await()
        .atMost(Duration.ofSeconds(30))
        .until(() ->
            jdbc.queryForObject(
                    "select count(*) from credentials where account_id = ?", Long.class, account)
                == 0);
    assertThat(
            jdbc.queryForObject(
                "select count(*) from sessions where account_id = ?", Long.class, account))
        .isZero();
    assertThat(signIn(email, PASSWORD).statusCode()).isEqualTo(401);

    signUp(email);
    assertThat(lastMessage(email).type()).isEqualTo("verify_email");
    assertThat(lastMessage(email).accountId()).isNotEqualTo(account);
  }

  // Helpers

  private String verifiedAccount() throws Exception {
    String email = unique();
    signUp(email);
    String link = lastMessage(email).link();
    String token = link.substring(link.indexOf("#token=") + 7);
    assertThat(post("/v1/email-verifications", "{\"token\":\"" + token + "\"}").statusCode())
        .isEqualTo(204);
    return email;
  }

  private void signUp(String email) throws Exception {
    assertThat(
            post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}")
                .statusCode())
        .isEqualTo(202);
  }

  private HttpResponse<String> signIn(String email, String password) throws Exception {
    return post("/v1/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
  }

  private HttpResponse<String> refresh(String refreshToken) throws Exception {
    return post("/v1/tokens", "{\"refresh_token\":\"" + refreshToken + "\"}");
  }

  private StandInAccountMessages.Sent lastMessage(String email) {
    return mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow();
  }

  private UUID account(String email) {
    return jdbc.queryForObject(
        "select account_id from credentials where lower(email) = lower(?)", UUID.class, email);
  }

  private String endReason(String sessionId) {
    return jdbc.queryForObject(
        "select end_reason from sessions where id = ?::uuid", String.class, sessionId);
  }

  private static String code(HttpResponse<String> response) throws Exception {
    return JSON.readTree(response.body()).get("code").asString();
  }

  private static Envelope envelope() {
    return Envelope.newBuilder()
        .setEventId(Ids.newId().toString())
        .setOccurredAt(Instant.now().toString())
        .setProducer("users")
        .build();
  }

  private static SessionStarted parse(byte[] bytes) {
    try {
      return SessionStarted.parseFrom(bytes);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  private static String unique() {
    return "person." + UUID.randomUUID() + "@example.test";
  }
}

package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.audit.v1.Events.ActionRecorded;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Password reset by email link (ACC-02). */
class PasswordResetTest extends IntegrationTest {

  static final String OLD = "the old password, forgotten";
  static final String NEW = "a brand new password for me";
  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired StandInAccountMessages mailbox;
  @Autowired JwtDecoder decoder;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void aLinkSetsANewPasswordAndEndsEverySession() throws Exception {
    String email = account();
    HttpResponse<String> before = signIn(email, OLD);
    String refresh = json(before).get("refresh_token").asString();

    assertThat(post("/v1/password-reset-links", "{\"email\":\"" + email + "\"}").statusCode())
        .isEqualTo(202);
    StandInAccountMessages.Sent sent = last(email);
    assertThat(sent.type()).isEqualTo("reset_password");
    assertThat(sent.link()).startsWith("https://app.test/reset-password#token=");

    assertThat(resetWith(token(sent), NEW).statusCode()).isEqualTo(204);
    assertThat(last(email).type()).isEqualTo("password_changed");
    assertThat(signIn(email, OLD).statusCode()).isEqualTo(401);
    assertThat(signIn(email, NEW).statusCode()).isEqualTo(201);
    assertThat(post("/v1/tokens", "{\"refresh_token\":\"" + refresh + "\"}").statusCode())
        .as("the old session ended")
        .isEqualTo(401);

    UUID account = UUID.fromString(decoder.decode(accessToken(before)).getSubject());
    assertThat(
            seen(
                "audit.action.recorded.v1",
                bytes -> {
                  ActionRecorded e = parse(bytes);
                  return e.getAction().equals("auth.password.reset")
                      && e.getActor().getAccountId().equals(account.toString());
                }))
        .isTrue();
  }

  @Test
  void aLinkWorksOnceAndOnlyFor30MinutesAndANewOneReplacesIt() throws Exception {
    String email = account();
    String first = requestLink(email);
    String second = requestLink(email);

    assertThat(code(resetWith(first, NEW))).as("replaced").isEqualTo("RESET_LINK_INVALID");
    assertThat(resetWith(second, NEW).statusCode()).isEqualTo(204);
    assertThat(code(resetWith(second, "yet another new password"))).isEqualTo("RESET_LINK_INVALID");

    String slow = requestLink(email);
    CLOCK.advance(Duration.ofMinutes(31));
    assertThat(code(resetWith(slow, "too late for this one"))).isEqualTo("RESET_LINK_INVALID");
  }

  @Test
  void aRefusedPasswordLeavesTheLinkWorking() throws Exception {
    String email = account();
    String token = requestLink(email);

    assertThat(code(resetWith(token, "short"))).isEqualTo("PASSWORD_TOO_SHORT");
    PWNED.breached.add("breached reset password");
    assertThat(code(resetWith(token, "breached reset password"))).isEqualTo("PASSWORD_BREACHED");
    assertThat(resetWith(token, NEW).statusCode()).isEqualTo(204);
  }

  @Test
  void theAnswerIsTheSameForAnAddressWithNoAccount() throws Exception {
    String nobody = "nobody." + UUID.randomUUID() + "@example.test";

    assertThat(post("/v1/password-reset-links", "{\"email\":\"" + nobody + "\"}").statusCode())
        .isEqualTo(202);
    assertThat(post("/v1/password-reset-links", "{\"email\":\"not an address\"}").statusCode())
        .isEqualTo(202);
    assertThat(mailbox.last(EmailAddress.parse(nobody).orElseThrow())).isEmpty();
  }

  @Test
  void aResetLiftsASignInLock() throws Exception {
    String email = account();
    for (int i = 0; i < 10; i++) {
      signIn(email, "a wrong password, again");
    }
    assertThat(signIn(email, OLD).statusCode()).isEqualTo(429);

    assertThat(resetWith(requestLink(email), NEW).statusCode()).isEqualTo(204);
    assertThat(signIn(email, NEW).statusCode()).isEqualTo(201);
  }

  // Helpers

  private String account() throws Exception {
    String email = "reset." + UUID.randomUUID() + "@example.test";
    post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + OLD + "\"}");
    return email;
  }

  private String requestLink(String email) throws Exception {
    post("/v1/password-reset-links", "{\"email\":\"" + email + "\"}");
    return token(last(email));
  }

  private HttpResponse<String> resetWith(String token, String password) throws Exception {
    return post(
        "/v1/password-resets", "{\"token\":\"" + token + "\",\"password\":\"" + password + "\"}");
  }

  private HttpResponse<String> signIn(String email, String password) throws Exception {
    return post("/v1/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + password + "\"}");
  }

  private StandInAccountMessages.Sent last(String email) {
    return mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow();
  }

  private static String token(StandInAccountMessages.Sent sent) {
    return sent.link().substring(sent.link().indexOf("#token=") + 7);
  }

  private static String accessToken(HttpResponse<String> response) {
    return json(response).get("access_token").asString();
  }

  private static String code(HttpResponse<String> response) {
    return json(response).get("code").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }

  private static ActionRecorded parse(byte[] bytes) {
    try {
      return ActionRecorded.parseFrom(bytes);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}

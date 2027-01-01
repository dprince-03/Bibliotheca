package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.audit.v1.Events.ActionRecorded;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.Totp;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Two-step sign-in with an authenticator app and backup codes (ACC-03, ACC-04). */
class TwoStepTest extends IntegrationTest {

  static final String PASSWORD = "two steps are better than one";
  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired JwtDecoder decoder;
  @Autowired StandInAccountMessages mailbox;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void settingUpNeedsACodeFromTheAppAndGivesBackupCodes() throws Exception {
    String email = account();
    String token = accessToken(signIn(email));

    assertThat(json(call("GET", "/v1/mfa", token, null)).get("totp").asBoolean()).isFalse();
    HttpResponse<String> setup =
        call("POST", "/v1/mfa/totp", token, "{\"password\":\"" + PASSWORD + "\"}");
    assertThat(setup.statusCode()).isEqualTo(201);
    assertThat(setup.headers().firstValue("Cache-Control")).hasValue("no-store");
    byte[] secret = base32(json(setup).get("secret").asString());
    assertThat(json(setup).get("otpauth_uri").asString()).startsWith("otpauth://totp/Bibliotheca?");

    assertThat(confirm(token, "000000").statusCode()).isEqualTo(400);
    HttpResponse<String> confirmed = confirm(token, now(secret));
    assertThat(confirmed.statusCode()).isEqualTo(200);
    assertThat(json(confirmed).get("backup_codes")).hasSize(10);

    JsonNode status = json(call("GET", "/v1/mfa", token, null));
    assertThat(status.get("totp").asBoolean()).isTrue();
    assertThat(status.get("backup_codes_left").asInt()).isEqualTo(10);
    assertThat(
            call("POST", "/v1/mfa/totp", token, "{\"password\":\"" + PASSWORD + "\"}").statusCode())
        .as("already on")
        .isEqualTo(409);
    UUID account = UUID.fromString(decoder.decode(token).getSubject());
    assertThat(
            seen(
                "audit.action.recorded.v1",
                bytes -> {
                  ActionRecorded e = parse(bytes);
                  return e.getAction().equals("auth.mfa.enabled")
                      && e.getActor().getAccountId().equals(account.toString());
                }))
        .isTrue();
  }

  @Test
  void signingInThenNeedsACodeAndTheTokenSaysSo() throws Exception {
    String email = account();
    byte[] secret = turnOn(email);

    HttpResponse<String> first = signIn(email);
    assertThat(first.statusCode()).isEqualTo(202);
    JsonNode challenge = json(first);
    assertThat(challenge.get("mfa_required").asBoolean()).isTrue();
    assertThat(challenge.get("expires_in").asLong()).isEqualTo(300);
    assertThat(challenge.has("access_token")).isFalse();

    String id = challenge.get("challenge").asString();
    HttpResponse<String> wrong = twoStep(id, "000000");
    assertThat(wrong.statusCode()).isEqualTo(401);
    assertThat(json(wrong).get("code").asString()).isEqualTo("MFA_CODE_INVALID");

    CLOCK.advance(Duration.ofSeconds(60)); // past the steps set-up used
    HttpResponse<String> right = twoStep(id, now(secret));
    assertThat(right.statusCode()).isEqualTo(201);
    assertThat(decoder.decode(accessToken(right)).getClaimAsStringList("amr"))
        .containsExactly("pwd", "otp", "mfa");
    assertThat(twoStep(id, now(secret)).statusCode()).as("a challenge works once").isEqualTo(401);

    HttpResponse<String> refreshed =
        post(
            "/v1/tokens",
            "{\"refresh_token\":\"" + json(right).get("refresh_token").asString() + "\"}");
    assertThat(decoder.decode(accessToken(refreshed)).getClaimAsStringList("amr")).contains("mfa");
  }

  @Test
  void anAppCodeWorksOnce() throws Exception {
    String email = account();
    byte[] secret = turnOn(email);
    CLOCK.advance(Duration.ofSeconds(60));
    String code = now(secret);

    assertThat(twoStep(challenge(email), code).statusCode()).isEqualTo(201);
    HttpResponse<String> replay = twoStep(challenge(email), code);
    assertThat(replay.statusCode()).isEqualTo(401);
    assertThat(json(replay).get("code").asString()).isEqualTo("MFA_CODE_INVALID");
  }

  @Test
  void aBackupCodeWorksOnceAndNewCodesReplaceTheOld() throws Exception {
    String email = account();
    String token = accessToken(signIn(email));
    byte[] secret = start(token);
    List<String> codes = codes(confirm(token, now(secret)));

    assertThat(twoStep(challenge(email), codes.get(0)).statusCode()).isEqualTo(201);
    assertThat(twoStep(challenge(email), codes.get(0)).statusCode()).isEqualTo(401);
    assertThat(json(call("GET", "/v1/mfa", token, null)).get("backup_codes_left").asInt())
        .isEqualTo(9);

    List<String> fresh =
        codes(call("POST", "/v1/mfa/backup-codes", token, "{\"code\":\"" + codes.get(1) + "\"}"));
    assertThat(fresh).hasSize(10);
    assertThat(twoStep(challenge(email), codes.get(2)).statusCode()).as("old codes").isEqualTo(401);
    assertThat(twoStep(challenge(email), fresh.get(0)).statusCode()).isEqualTo(201);
  }

  @Test
  void aChallengeEndsAfterFiveWrongCodesOrFiveMinutes() throws Exception {
    String email = account();
    byte[] secret = turnOn(email);
    CLOCK.advance(Duration.ofSeconds(60));

    String guessed = challenge(email);
    for (int i = 0; i < 5; i++) {
      assertThat(twoStep(guessed, "00000" + i).statusCode()).isEqualTo(401);
    }
    HttpResponse<String> dead = twoStep(guessed, now(secret));
    assertThat(json(dead).get("code").asString()).isEqualTo("MFA_CHALLENGE_INVALID");

    String slow = challenge(email);
    CLOCK.advance(Duration.ofMinutes(6));
    assertThat(json(twoStep(slow, now(secret))).get("code").asString())
        .isEqualTo("MFA_CHALLENGE_INVALID");
  }

  @Test
  void turningItOffNeedsACodeAndSignInIsOneStepAgain() throws Exception {
    String email = account();
    String token = accessToken(signIn(email));
    byte[] secret = start(token);
    List<String> codes = codes(confirm(token, now(secret)));

    assertThat(call("POST", "/v1/mfa/totp/removals", token, "{\"code\":\"111111\"}").statusCode())
        .isEqualTo(400);
    assertThat(
            call("POST", "/v1/mfa/totp/removals", token, "{\"code\":\"" + codes.get(0) + "\"}")
                .statusCode())
        .isEqualTo(204);

    assertThat(signIn(email).statusCode()).isEqualTo(201);
    assertThat(json(call("GET", "/v1/mfa", token, null)).get("backup_codes_left").asInt()).isZero();
  }

  @Test
  void aRememberedDeviceSkipsTheCodeForThirtyDays() throws Exception {
    String email = account();
    String device = remembered(email, turnOn(email));

    HttpResponse<String> skipped = signInOn(email, PASSWORD, device);
    assertThat(skipped.statusCode()).isEqualTo(201);
    assertThat(decoder.decode(accessToken(skipped)).getClaimAsStringList("amr"))
        .as("no code was entered")
        .containsExactly("pwd");
    assertThat(json(skipped).has("device_token")).as("the 30 days do not start again").isFalse();

    assertThat(signInOn(email, "not the right password", device).statusCode()).isEqualTo(401);
    assertThat(signIn(email).statusCode()).as("another device").isEqualTo(202);
    assertThat(signInOn(email, PASSWORD, "made-up").statusCode()).isEqualTo(202);
    assertThat(signInOn(email, PASSWORD, "x".repeat(5000)).statusCode()).isEqualTo(202);

    CLOCK.advance(Duration.ofDays(30).minusMinutes(2));
    assertThat(signInOn(email, PASSWORD, device).statusCode()).isEqualTo(201);
    CLOCK.advance(Duration.ofMinutes(3));
    assertThat(signInOn(email, PASSWORD, device).statusCode()).isEqualTo(202);
  }

  @Test
  void aDeviceIsRememberedOnlyWhenAskedAndOnlyForItsOwnAccount() throws Exception {
    String mine = account();
    byte[] secret = turnOn(mine);
    CLOCK.advance(Duration.ofSeconds(60));
    assertThat(json(twoStep(challenge(mine), now(secret))).has("device_token")).isFalse();
    String device = remembered(mine, secret);

    String theirs = account();
    turnOn(theirs);
    assertThat(signInOn(theirs, PASSWORD, device).statusCode()).isEqualTo(202);
  }

  @Test
  void signingOutEverywhereElseOrTurningTwoStepOffForgetsEveryDevice() throws Exception {
    String email = account();
    byte[] secret = turnOn(email);
    String device = remembered(email, secret);
    String token = accessToken(signInOn(email, PASSWORD, device));

    assertThat(call("POST", "/v1/sessions/others/removals", token, null).statusCode())
        .isEqualTo(204);
    assertThat(signInOn(email, PASSWORD, device).statusCode()).isEqualTo(202);

    String again = remembered(email, secret);
    CLOCK.advance(Duration.ofSeconds(60));
    assertThat(
            call("POST", "/v1/mfa/totp/removals", token, "{\"code\":\"" + now(secret) + "\"}")
                .statusCode())
        .isEqualTo(204);
    turnOn(email);
    assertThat(signInOn(email, PASSWORD, again).statusCode())
        .as("remembered before it was turned off")
        .isEqualTo(202);
  }

  @Test
  void aPasswordResetForgetsEveryDevice() throws Exception {
    String email = account();
    String device = remembered(email, turnOn(email));

    post("/v1/password-reset-links", "{\"email\":\"" + email + "\"}");
    String link = mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow().link();
    String fresh = "a brand new password";
    assertThat(
            post(
                    "/v1/password-resets",
                    "{\"token\":\""
                        + link.substring(link.indexOf("#token=") + 7)
                        + "\",\"password\":\""
                        + fresh
                        + "\"}")
                .statusCode())
        .isEqualTo(204);
    assertThat(signInOn(email, fresh, device).statusCode()).isEqualTo(202);
  }

  @Test
  void everyCallNeedsAToken() throws Exception {
    assertThat(call("GET", "/v1/mfa", null, null).statusCode()).isEqualTo(401);
    assertThat(call("POST", "/v1/mfa/totp", null, null).statusCode()).isEqualTo(401);
  }

  // Helpers

  private String account() throws Exception {
    String email = "two.step." + UUID.randomUUID() + "@example.test";
    post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
    String link = mailbox.last(EmailAddress.parse(email).orElseThrow()).orElseThrow().link();
    post(
        "/v1/email-verifications",
        "{\"token\":\"" + link.substring(link.indexOf("#token=") + 7) + "\"}");
    return email;
  }

  private byte[] turnOn(String email) throws Exception {
    String token = accessToken(signIn(email));
    byte[] secret = start(token);
    assertThat(confirm(token, now(secret)).statusCode()).isEqualTo(200);
    return secret;
  }

  private byte[] start(String token) throws Exception {
    return base32(
        json(call("POST", "/v1/mfa/totp", token, "{\"password\":\"" + PASSWORD + "\"}"))
            .get("secret")
            .asString());
  }

  private HttpResponse<String> confirm(String token, String code) throws Exception {
    return call("POST", "/v1/mfa/totp/confirmations", token, "{\"code\":\"" + code + "\"}");
  }

  private HttpResponse<String> signIn(String email) throws Exception {
    return post("/v1/sessions", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
  }

  private HttpResponse<String> signInOn(String email, String password, String device)
      throws Exception {
    return post(
        "/v1/sessions",
        JSON.writeValueAsString(
            java.util.Map.of("email", email, "password", password, "device_token", device)));
  }

  /** Signs in with a code, asks to be remembered, and returns the device's token. */
  private String remembered(String email, byte[] secret) throws Exception {
    CLOCK.advance(Duration.ofSeconds(60));
    JsonNode tokens =
        json(
            post(
                "/v1/sessions/two-step",
                JSON.writeValueAsString(
                    java.util.Map.of(
                        "challenge",
                        challenge(email),
                        "code",
                        now(secret),
                        "remember_device",
                        true))));
    assertThat(tokens.get("device_token_expires_in").asLong()).isEqualTo(30 * 24 * 60 * 60);
    return tokens.get("device_token").asString();
  }

  private String challenge(String email) throws Exception {
    HttpResponse<String> response = signIn(email);
    assertThat(response.statusCode()).isEqualTo(202);
    return json(response).get("challenge").asString();
  }

  private HttpResponse<String> twoStep(String challenge, String code) throws Exception {
    return post(
        "/v1/sessions/two-step", "{\"challenge\":\"" + challenge + "\",\"code\":\"" + code + "\"}");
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

  private static String now(byte[] secret) {
    return Totp.code(secret, Totp.step(CLOCK.instant()));
  }

  private static String accessToken(HttpResponse<String> response) {
    return json(response).get("access_token").asString();
  }

  private static List<String> codes(HttpResponse<String> response) {
    List<String> codes = new ArrayList<>();
    json(response).get("backup_codes").forEach(c -> codes.add(c.asString()));
    return codes;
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

  static byte[] base32(String text) {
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
}

package org.bibliotheca.users;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.auth.v1.Events.AccountRegistered;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The signed-in person's account, profile and preferences ({@code /v1/me}). */
class MeTest extends IntegrationTest {

  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired JdbcTemplate jdbc;

  @Test
  void signUpMakesThePersonOnce() throws Exception {
    UUID account = Ids.newId();
    byte[] event = registered(account);
    publish("auth.account.registered.v1", account.toString(), event);
    publish("auth.account.registered.v1", account.toString(), event); // delivered twice

    await().atMost(Duration.ofSeconds(30)).until(() -> exists(account));
    JsonNode me = json(call("GET", "/v1/me", account, null));
    assertThat(me.get("account_id").asString()).isEqualTo(account.toString());
    assertThat(me.get("status").asString()).isEqualTo("active");
    assertThat(me.get("display_name").isNull()).isTrue();
  }

  @Test
  void anUnreadableEventIsSkippedAndTheNextStillArrives() throws Exception {
    publish("auth.account.registered.v1", "x", new byte[] {1, 2, 3});
    UUID account = Ids.newId();
    publish("auth.account.registered.v1", account.toString(), registered(account));

    await().atMost(Duration.ofSeconds(30)).until(() -> exists(account));
  }

  @Test
  void theFirstCallMakesThePersonIfTheEventIsLate() throws Exception {
    UUID account = Ids.newId();

    assertThat(call("GET", "/v1/me", account, null).statusCode()).isEqualTo(200);
    assertThat(exists(account)).isTrue();
  }

  @Test
  void refusesNamesThatMisleadAndHugeLanguages() throws Exception {
    UUID account = Ids.newId();
    for (String name : List.of("Ada\\u202egnp.exe", "\\u200b\\u200b", "a\\u0000b", "\\ud800")) {
      HttpResponse<String> response =
          call("PATCH", "/v1/me", account, "{\"display_name\":\"" + name + "\"}");
      assertThat(response.statusCode()).as(name).isEqualTo(400);
      assertThat(response.body()).contains("DISPLAY_NAME_INVALID");
    }
    HttpResponse<String> huge =
        call("PATCH", "/v1/me", account, "{\"language\":\"en" + "-aaaaaaaa".repeat(20_000) + "\"}");
    assertThat(huge.statusCode()).isEqualTo(400);

    for (String name :
        List.of("أحمد", "👩‍👩‍👧 Ada", "O'Brien")) { // the family emoji holds joiners
      assertThat(
              call("PATCH", "/v1/me", account, "{\"display_name\":\"" + name + "\"}").statusCode())
          .as(name)
          .isEqualTo(200);
    }
  }

  @Test
  void changesTheProfileByMergePatch() throws Exception {
    UUID account = Ids.newId();

    JsonNode set =
        json(
            call(
                "PATCH",
                "/v1/me",
                account,
                "{\"display_name\":\"  Ada Reader  \",\"language\":\"pt-BR\",\"country\":\"NG\"}"));
    assertThat(set.get("display_name").asString()).isEqualTo("Ada Reader");
    assertThat(set.get("language").asString()).isEqualTo("pt-BR");

    JsonNode kept = json(call("PATCH", "/v1/me", account, "{\"country\":null}"));
    assertThat(kept.get("display_name").asString()).as("left out: kept").isEqualTo("Ada Reader");
    assertThat(kept.get("country").isNull()).as("null: cleared").isTrue();
    assertThat(json(call("GET", "/v1/me", account, null)).get("language").asString())
        .isEqualTo("pt-BR");
  }

  @Test
  void refusesBadValuesAndUnknownFields() throws Exception {
    UUID account = Ids.newId();

    assertThat(
            code(call("PATCH", "/v1/me", account, "{\"display_name\":\"" + "x".repeat(81) + "\"}")))
        .isEqualTo("DISPLAY_NAME_INVALID");
    assertThat(code(call("PATCH", "/v1/me", account, "{\"language\":\"English\"}")))
        .isEqualTo("LANGUAGE_INVALID");
    assertThat(code(call("PATCH", "/v1/me", account, "{\"country\":\"ng\"}")))
        .isEqualTo("COUNTRY_INVALID");
    assertThat(code(call("PATCH", "/v1/me", account, "{\"status\":\"active\"}")))
        .isEqualTo("FIELD_UNKNOWN");
    assertThat(code(call("PATCH", "/v1/me", account, "{\"country\":7}")))
        .isEqualTo("FIELD_INVALID");
    assertThat(code(call("PATCH", "/v1/me", account, "[]"))).isEqualTo("PATCH_INVALID");
  }

  @Test
  void preferencesStartAtTheDefaultsAndCannotBeCleared() throws Exception {
    UUID account = Ids.newId();

    JsonNode defaults = json(call("GET", "/v1/me/preferences", account, null));
    assertThat(defaults.get("theme").asString()).isEqualTo("system");
    assertThat(defaults.get("text_size").asString()).isEqualTo("medium");
    assertThat(defaults.get("low_data_mode").asBoolean()).isFalse();

    JsonNode changed =
        json(
            call(
                "PATCH",
                "/v1/me/preferences",
                account,
                "{\"low_data_mode\":true,\"theme\":\"sepia\",\"dyslexia_font\":true}"));
    assertThat(changed.get("low_data_mode").asBoolean()).isTrue();
    assertThat(changed.get("theme").asString()).isEqualTo("sepia");
    assertThat(changed.get("text_size").asString()).isEqualTo("medium");

    assertThat(code(call("PATCH", "/v1/me/preferences", account, "{\"theme\":\"neon\"}")))
        .isEqualTo("THEME_INVALID");
    assertThat(code(call("PATCH", "/v1/me/preferences", account, "{\"theme\":null}")))
        .isEqualTo("PREFERENCE_REQUIRED");
  }

  @Test
  void needsAToken() throws Exception {
    assertThat(call("GET", "/v1/me", null, null).statusCode()).isEqualTo(401);
    assertThat(call("PATCH", "/v1/me/preferences", null, "{}").statusCode()).isEqualTo(401);
  }

  private boolean exists(UUID account) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "select exists (select 1 from accounts where id = ?)", Boolean.class, account));
  }

  private static byte[] registered(UUID account) {
    return AccountRegistered.newBuilder()
        .setEnvelope(envelope("auth"))
        .setAccountId(account.toString())
        .build()
        .toByteArray();
  }

  private static String code(HttpResponse<String> response) {
    return json(response).get("code").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }
}

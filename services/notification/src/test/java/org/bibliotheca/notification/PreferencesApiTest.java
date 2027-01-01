package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** A person's message preferences ({@code /v1/preferences}). */
class PreferencesApiTest extends IntegrationTest {

  private static final String NIGHT =
      "{\"quiet_hours\":{\"start\":\"22:00\",\"end\":\"07:00\",\"time_zone\":\"Africa/Lagos\"}}";

  private final UUID account = Ids.newId();

  @Test
  void startsWithEverythingOnAndNoQuietHours() throws Exception {
    JsonNode p = json(call("GET", "/v1/preferences", account, null));
    assertThat(p.get("push").asBoolean()).isTrue();
    assertThat(p.get("email").asBoolean()).isTrue();
    assertThat(p.get("quiet_hours").isNull()).isTrue();
  }

  @Test
  void changesOnlyWhatIsSent() throws Exception {
    json(patch(NIGHT));
    json(patch("{\"push\":false}"));
    json(patch("{\"quiet_hours\":{\"end\":\"06:30\"}}"));

    JsonNode p = json(call("GET", "/v1/preferences", account, null));
    assertThat(p.get("push").asBoolean()).isFalse();
    assertThat(p.get("email").asBoolean()).isTrue();
    assertThat(p.get("quiet_hours").get("start").asString()).isEqualTo("22:00");
    assertThat(p.get("quiet_hours").get("end").asString()).isEqualTo("06:30");
    assertThat(p.get("quiet_hours").get("time_zone").asString()).isEqualTo("Africa/Lagos");

    assertThat(json(patch("{\"quiet_hours\":null}")).get("quiet_hours").isNull()).isTrue();
  }

  @Test
  void changesAtTheSameMomentAllStay() throws Exception {
    for (int i = 0; i < 20; i++) {
      UUID person = Ids.newId();
      try (ExecutorService pool = Executors.newFixedThreadPool(2)) {
        pool.invokeAll(
            List.of(
                () -> call("PATCH", "/v1/preferences", person, "{\"push\":false}"),
                () -> call("PATCH", "/v1/preferences", person, "{\"email\":false}")));
      }
      JsonNode p = json(call("GET", "/v1/preferences", person, null));
      assertThat(p.get("push").asBoolean()).isFalse();
      assertThat(p.get("email").asBoolean()).isFalse();
    }
  }

  @Test
  void refusesBadValues() throws Exception {
    assertThat(code(patch("{\"sms\":true}"))).isEqualTo("FIELD_UNKNOWN");
    assertThat(code(patch("{\"push\":null}"))).isEqualTo("FIELD_INVALID");
    assertThat(code(patch("[]"))).isEqualTo("PATCH_INVALID");
    assertThat(code(patch("{\"quiet_hours\":{\"start\":\"22:00\"}}")))
        .isEqualTo("QUIET_HOURS_INVALID");
    assertThat(code(patch(NIGHT.replace("07:00", "22:00")))).isEqualTo("QUIET_HOURS_INVALID");
    assertThat(code(patch(NIGHT.replace("07:00", "7am")))).isEqualTo("QUIET_HOURS_INVALID");
    assertThat(code(patch(NIGHT.replace("Africa/Lagos", "+01:00")))).isEqualTo("TIME_ZONE_INVALID");
  }

  @Test
  void needsATokenAndGoesWithTheAccount() throws Exception {
    assertThat(call("GET", "/v1/preferences", null, null).statusCode()).isEqualTo(401);
    json(patch("{\"push\":false}"));

    publish("users.account.deleted.v1", account.toString(), InboxTest.deleted(account));

    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> json(call("GET", "/v1/preferences", account, null)).get("push").asBoolean());
  }

  private HttpResponse<String> patch(String body) throws Exception {
    return call("PATCH", "/v1/preferences", account, body);
  }

  private static String code(HttpResponse<String> response) {
    assertThat(response.statusCode()).isEqualTo(400);
    return new ObjectMapper().readTree(response.body()).get("code").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    return new ObjectMapper().readTree(response.body());
  }
}

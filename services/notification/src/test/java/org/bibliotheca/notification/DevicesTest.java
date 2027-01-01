package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Push devices ({@code /v1/devices}). */
class DevicesTest extends IntegrationTest {

  private final UUID account = Ids.newId();
  private final UUID phone = UUID.randomUUID();
  private final String pushToken = "push-" + UUID.randomUUID();

  @Test
  void registersOnceHoweverOftenTheAppStartsAndNeverShowsTheToken() throws Exception {
    register(account, phone, pushToken);
    HttpResponse<String> again = register(account, phone, pushToken);

    assertThat(again.statusCode()).isEqualTo(200);
    assertThat(again.body()).doesNotContain(pushToken);
    HttpResponse<String> list = call("GET", "/v1/devices", account, null);
    assertThat(list.body()).doesNotContain(pushToken);
    assertThat(items(list)).hasSize(1);
    assertThat(items(list).get(0).get("id").asString()).isEqualTo(phone.toString());
    assertThat(items(list).get(0).get("platform").asString()).isEqualTo("android");
  }

  @Test
  void aSharedPhoneBelongsToWhoeverSignedInLast() throws Exception {
    UUID next = Ids.newId();
    register(account, phone, pushToken);

    register(next, phone, pushToken);

    assertThat(devices(account)).isEmpty();
    assertThat(devices(next)).hasSize(1);
  }

  @Test
  void aReinstalledAppReplacesItsOldSelf() throws Exception {
    UUID reinstalled = UUID.randomUUID();
    register(account, phone, pushToken);

    register(account, reinstalled, pushToken);

    assertThat(devices(account)).hasSize(1);
    assertThat(devices(account).get(0).get("id").asString()).isEqualTo(reinstalled.toString());
  }

  @Test
  void keepsTheTwentyUsedLast() throws Exception {
    register(account, phone, pushToken);
    for (int i = 0; i < 20; i++) {
      register(account, UUID.randomUUID(), "push-" + UUID.randomUUID());
    }

    assertThat(devices(account)).hasSize(20);
    assertThat(devices(account).toString()).as("the oldest went").doesNotContain(phone.toString());
  }

  @Test
  void onlyItsOwnerRemovesIt() throws Exception {
    register(account, phone, pushToken);

    assertThat(call("DELETE", "/v1/devices/" + phone, Ids.newId(), null).statusCode())
        .isEqualTo(404);
    assertThat(devices(account)).hasSize(1);
    assertThat(call("DELETE", "/v1/devices/" + phone, account, null).statusCode()).isEqualTo(204);
    assertThat(devices(account)).isEmpty();
  }

  @Test
  void refusesBadValuesAndNoToken() throws Exception {
    String path = "/v1/devices/" + phone;
    assertThat(call("PUT", path, account, "{\"platform\":\"fridge\",\"push_token\":\"x\"}").body())
        .contains("PLATFORM_UNKNOWN");
    assertThat(call("PUT", path, account, "{\"platform\":\"ios\"}").body())
        .contains("VALIDATION_FAILED");
    assertThat(call("GET", "/v1/devices", null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void goesWithTheAccount() throws Exception {
    register(account, phone, pushToken);

    publish("users.account.deleted.v1", account.toString(), InboxTest.deleted(account));

    await().atMost(Duration.ofSeconds(30)).until(() -> devices(account).isEmpty());
  }

  private HttpResponse<String> register(UUID who, UUID device, String token) throws Exception {
    return call(
        "PUT",
        "/v1/devices/" + device,
        who,
        "{\"platform\":\"android\",\"push_token\":\"" + token + "\"}");
  }

  private JsonNode devices(UUID who) throws Exception {
    return items(call("GET", "/v1/devices", who, null));
  }

  private static JsonNode items(HttpResponse<String> response) {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    return new ObjectMapper().readTree(response.body()).get("items");
  }
}

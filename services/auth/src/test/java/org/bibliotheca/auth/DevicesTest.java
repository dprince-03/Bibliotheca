package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The person's sessions and devices, and signing them out (ACC-06). */
class DevicesTest extends IntegrationTest {

  static final String PASSWORD = "one account, many devices";
  static final ObjectMapper JSON = new ObjectMapper();

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void listsTheSessionsThatStillWorkAndMarksThisOne() throws Exception {
    String email = account();
    JsonNode laptop = json(signIn(email, "Firefox on Linux"));
    JsonNode phone = json(signIn(email, "  Pixel\n8  "));
    JsonNode tablet = json(signIn(email, null));
    signOut(tablet);

    HttpResponse<String> response = call("GET", "/v1/sessions", token(phone));
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
    List<JsonNode> items = items(response);
    assertThat(items)
        .extracting(i -> i.get("id").asString())
        .containsExactlyInAnyOrder(sid(laptop), sid(phone));
    JsonNode me =
        items.stream().filter(i -> i.get("current").asBoolean()).findFirst().orElseThrow();
    assertThat(me.get("id").asString()).isEqualTo(sid(phone));
    assertThat(me.get("device_name").asString()).as("cleaned").isEqualTo("Pixel 8");
    assertThat(me.get("two_step").asBoolean()).isFalse();
    assertThat(me.has("signed_in_at")).isTrue();
  }

  @Test
  void leavesOutSessionsPastTheirIdleLimit() throws Exception {
    String email = account();
    signIn(email, "Old laptop");
    CLOCK.advance(Duration.ofDays(31));
    JsonNode fresh = json(signIn(email, "New laptop"));

    assertThat(items(call("GET", "/v1/sessions", token(fresh))))
        .extracting(i -> i.get("device_name").asString())
        .containsExactly("New laptop");
  }

  @Test
  void signsOutAnotherDeviceButOnlyYourOwn() throws Exception {
    String email = account();
    JsonNode laptop = json(signIn(email, "Laptop"));
    JsonNode phone = json(signIn(email, "Phone"));
    JsonNode stranger = json(signIn(account(), "Stranger"));

    assertThat(call("DELETE", "/v1/sessions/" + sid(laptop), token(phone)).statusCode())
        .isEqualTo(204);
    assertThat(refresh(laptop).statusCode()).isEqualTo(401);

    assertThat(call("DELETE", "/v1/sessions/" + sid(stranger), token(phone)).statusCode())
        .as("same answer, nothing done")
        .isEqualTo(204);
    assertThat(refresh(stranger).statusCode()).isEqualTo(200);
  }

  @Test
  void signsOutEverywhereElse() throws Exception {
    String email = account();
    JsonNode one = json(signIn(email, "One"));
    JsonNode two = json(signIn(email, "Two"));
    JsonNode here = json(signIn(email, "Here"));

    assertThat(call("POST", "/v1/sessions/others/removals", token(here)).statusCode())
        .isEqualTo(204);
    assertThat(refresh(one).statusCode()).isEqualTo(401);
    assertThat(refresh(two).statusCode()).isEqualTo(401);
    assertThat(refresh(here).statusCode()).isEqualTo(200);
  }

  @Test
  void needsAToken() throws Exception {
    assertThat(call("GET", "/v1/sessions", null).statusCode()).isEqualTo(401);
    assertThat(call("POST", "/v1/sessions/others/removals", null).statusCode()).isEqualTo(401);
    assertThat(call("DELETE", "/v1/sessions/" + UUID.randomUUID(), null).statusCode())
        .isEqualTo(401);
  }

  // Helpers

  private String account() throws Exception {
    String email = "devices." + UUID.randomUUID() + "@example.test";
    post("/v1/accounts", "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"}");
    return email;
  }

  private HttpResponse<String> signIn(String email, String device) throws Exception {
    String name = device == null ? "" : ",\"device_name\":" + JSON.writeValueAsString(device);
    return post(
        "/v1/sessions",
        "{\"email\":\"" + email + "\",\"password\":\"" + PASSWORD + "\"" + name + "}");
  }

  private void signOut(JsonNode tokens) throws Exception {
    assertThat(call("DELETE", "/v1/sessions/current", token(tokens)).statusCode()).isEqualTo(204);
  }

  private HttpResponse<String> refresh(JsonNode tokens) throws Exception {
    return post(
        "/v1/tokens", "{\"refresh_token\":\"" + tokens.get("refresh_token").asString() + "\"}");
  }

  private HttpResponse<String> call(String method, String path, String token) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .method(method, HttpRequest.BodyPublishers.noBody());
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  private static List<JsonNode> items(HttpResponse<String> response) {
    List<JsonNode> items = new ArrayList<>();
    json(response).get("items").forEach(items::add);
    return items;
  }

  private static String token(JsonNode tokens) {
    return tokens.get("access_token").asString();
  }

  private static String sid(JsonNode tokens) {
    return tokens.get("session_id").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }
}

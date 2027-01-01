package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.auth.v1.Events.SessionStarted;
import bibliotheca.users.v1.Events.AccountDeleted;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** In-app messages ({@code /v1/inbox}), from event to screen. */
class InboxTest extends IntegrationTest {

  private final UUID account = Ids.newId();

  @Test
  void aSignInShowsOnceHoweverOftenTheEventArrives() throws Exception {
    UUID session = Ids.newId();
    byte[] event = started(account, session);
    publish("auth.session.started.v1", account.toString(), event);
    publish("auth.session.started.v1", account.toString(), event);
    UUID last = Ids.newId(); // same key, so handled after both: the repeat has been seen
    publish("auth.session.started.v1", account.toString(), started(account, last));

    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> list(account, "").toString().contains(last.toString()));
    JsonNode items = list(account, "").get("items");
    assertThat(items).hasSize(2);
    JsonNode first = items.get(1);
    assertThat(first.get("type").asString()).isEqualTo("new_sign_in");
    assertThat(first.get("payload_ids").get("session_id").asString()).isEqualTo(session.toString());
    assertThat(first.get("read_at").isNull()).isTrue();
  }

  @Test
  void pagesFromNewestToOldest() throws Exception {
    for (int i = 0; i < 3; i++) {
      signIn(account);
    }
    waitFor(account, 3);

    JsonNode one = list(account, "?limit=2");
    JsonNode two = list(account, "?limit=2&cursor=" + one.get("next_cursor").asString());

    assertThat(one.get("items")).hasSize(2);
    assertThat(two.get("items")).hasSize(1);
    assertThat(two.get("next_cursor").isNull()).isTrue();
    assertThat(one.get("items").get(0).get("id").asString())
        .isGreaterThan(one.get("items").get(1).get("id").asString());
    assertThat(one.get("items").get(1).get("id").asString())
        .isGreaterThan(two.get("items").get(0).get("id").asString());
    assertThat(call("GET", "/v1/inbox?cursor=x", account, null).body()).contains("INVALID_CURSOR");
    assertThat(call("GET", "/v1/inbox?limit=0", account, null).statusCode()).isEqualTo(400);
  }

  @Test
  void marksOneReadAndUnread() throws Exception {
    signIn(account);
    waitFor(account, 1);
    String id = list(account, "").get("items").get(0).get("id").asString();

    HttpResponse<String> read = call("PATCH", "/v1/inbox/" + id, account, "{\"read\":true}");
    assertThat(json(read).get("read_at").isNull()).isFalse();
    assertThat(list(account, "").get("unread_count").asInt()).isZero();

    call("PATCH", "/v1/inbox/" + id, account, "{\"read\":false}");
    assertThat(list(account, "").get("unread_count").asInt()).isEqualTo(1);
  }

  @Test
  void markAllLeavesWhatThePersonHasNotSeen() throws Exception {
    signIn(account);
    signIn(account);
    waitFor(account, 2);
    String newestSeen = list(account, "").get("items").get(0).get("id").asString();
    signIn(account);
    waitFor(account, 3);

    HttpResponse<String> done =
        call("POST", "/v1/inbox/reads", account, "{\"up_to\":\"" + newestSeen + "\"}");

    assertThat(done.statusCode()).isEqualTo(204);
    JsonNode inbox = list(account, "");
    assertThat(inbox.get("unread_count").asInt()).isEqualTo(1);
    assertThat(inbox.get("items").get(0).get("read_at").isNull()).isTrue();
  }

  @Test
  void nobodyReachesAnothersMessages() throws Exception {
    signIn(account);
    waitFor(account, 1);
    String id = list(account, "").get("items").get(0).get("id").asString();
    UUID other = Ids.newId();

    assertThat(list(other, "").get("items")).isEmpty();
    assertThat(call("PATCH", "/v1/inbox/" + id, other, "{\"read\":true}").statusCode())
        .isEqualTo(404);
    call("POST", "/v1/inbox/reads", other, "{\"up_to\":\"" + id + "\"}");
    assertThat(list(account, "").get("unread_count").asInt()).isEqualTo(1);
    assertThat(call("GET", "/v1/inbox", null, null).statusCode()).isEqualTo(401);
  }

  @Test
  void aDeletedAccountLeavesNothing() throws Exception {
    signIn(account);
    waitFor(account, 1);

    publish("users.account.deleted.v1", account.toString(), deleted(account));

    waitFor(account, 0);
  }

  @Test
  void anUnreadableEventIsSkippedAndTheNextStillArrives() throws Exception {
    publish("auth.session.started.v1", "x", new byte[] {1, 2, 3});
    signIn(account);

    waitFor(account, 1);
  }

  private static void signIn(UUID account) {
    publish("auth.session.started.v1", account.toString(), started(account, Ids.newId()));
  }

  private void waitFor(UUID account, int items) {
    await()
        .atMost(Duration.ofSeconds(30))
        .until(() -> list(account, "").get("items").size() == items);
  }

  private JsonNode list(UUID account, String query) throws Exception {
    return json(call("GET", "/v1/inbox" + query, account, null));
  }

  private static byte[] started(UUID account, UUID session) {
    return SessionStarted.newBuilder()
        .setEnvelope(envelope("auth"))
        .setAccountId(account.toString())
        .setSessionId(session.toString())
        .build()
        .toByteArray();
  }

  static byte[] deleted(UUID account) {
    return AccountDeleted.newBuilder()
        .setEnvelope(envelope("users"))
        .setAccountId(account.toString())
        .build()
        .toByteArray();
  }

  private static JsonNode json(HttpResponse<String> response) {
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    return new ObjectMapper().readTree(response.body());
  }
}

package org.bibliotheca.audit;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.awaitility.Awaitility.await;

import com.jayway.jsonpath.JsonPath;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.simple.JdbcClient;

class AuditServiceTest extends IntegrationTest {

  @Autowired JdbcClient jdbc;

  @Test
  void answersLivenessAndReadiness() throws Exception {
    assertThat(get("/healthz", null).statusCode()).isEqualTo(200);
    assertThat(get("/readyz", null).statusCode()).isEqualTo(200);
  }

  @Test
  void anEventBecomesARecordThatStaffCanRead() throws Exception {
    UUID actor = Ids.newId();
    UUID tenant = Ids.newId();
    UUID eventId =
        publish(
            "library.application.rejected",
            actor,
            tenant,
            "app-1",
            Instant.parse("2026-12-26T09:30:00.123456Z"));

    String body = awaitPage("?tenant_id=" + tenant, 1);
    assertThat(JsonPath.<String>read(body, "$.items[0].id")).isEqualTo(eventId.toString());
    assertThat(JsonPath.<String>read(body, "$.items[0].occurred_at"))
        .isEqualTo("2026-12-26T09:30:00.123456Z");
    assertThat(JsonPath.<String>read(body, "$.items[0].producer")).isEqualTo("library");
    assertThat(JsonPath.<String>read(body, "$.items[0].action"))
        .isEqualTo("library.application.rejected");
    assertThat(JsonPath.<String>read(body, "$.items[0].actor.type")).isEqualTo("account");
    assertThat(JsonPath.<String>read(body, "$.items[0].actor.account_id"))
        .isEqualTo(actor.toString());
    assertThat(JsonPath.<String>read(body, "$.items[0].target.id")).isEqualTo("app-1");
    assertThat(JsonPath.<String>read(body, "$.items[0].reason_code"))
        .isEqualTo("DOCUMENTS_UNREADABLE");
    assertThat(JsonPath.<String>read(body, "$.items[0].trace_id"))
        .isEqualTo("4bf92f3577b34da6a3ce929d0e0e4736");
    assertThat(JsonPath.<String>read(body, "$.next_cursor")).isNull();
  }

  @Test
  void aRepeatedEventIsKeptOnce() throws Exception {
    UUID tenant = Ids.newId();
    UUID eventId = Ids.newId();
    byte[] message =
        message(eventId, "auth.staff.signed-in", Ids.newId(), tenant, null, Instant.now());
    publish(eventId, message);
    publish(eventId, message);
    UUID marker = publish("auth.staff.signed-in", Ids.newId(), tenant, null, Instant.now());

    // The second event is read after both copies, so once it is kept the copies were handled.
    String body = awaitPage("?tenant_id=" + tenant, 2);
    assertThat(JsonPath.<List<String>>read(body, "$.items[*].id"))
        .containsExactlyInAnyOrder(eventId.toString(), marker.toString());
  }

  @Test
  void anInvalidEventIsSkippedAndTheNextIsStillKept() throws Exception {
    UUID tenant = Ids.newId();
    publish(Ids.newId(), new byte[] {1, 2, 3}); // not protobuf
    publish("Library rejected Ann", Ids.newId(), tenant, null, Instant.now()); // not a code
    UUID good = publish("library.application.approved", Ids.newId(), tenant, null, Instant.now());

    String body = awaitPage("?tenant_id=" + tenant, 1);
    assertThat(JsonPath.<String>read(body, "$.items[0].id")).isEqualTo(good.toString());
  }

  @Test
  void pagesNewestFirstWithACursor() throws Exception {
    UUID actor = Ids.newId();
    Instant start = Instant.parse("2026-12-01T00:00:00Z");
    for (int i = 0; i < 5; i++) {
      publish("users.role.granted", actor, null, null, start.plusSeconds(i));
    }
    awaitPage("?actor_account_id=" + actor, 5);

    String first = page("?actor_account_id=" + actor + "&limit=2");
    String second =
        page(
            "?actor_account_id="
                + actor
                + "&limit=2&cursor="
                + JsonPath.read(first, "$.next_cursor"));
    String third =
        page(
            "?actor_account_id="
                + actor
                + "&limit=2&cursor="
                + JsonPath.read(second, "$.next_cursor"));
    assertThat(JsonPath.<List<String>>read(first, "$.items[*].occurred_at"))
        .containsExactly("2026-12-01T00:00:04Z", "2026-12-01T00:00:03Z");
    assertThat(JsonPath.<List<String>>read(second, "$.items[*].occurred_at"))
        .containsExactly("2026-12-01T00:00:02Z", "2026-12-01T00:00:01Z");
    assertThat(JsonPath.<List<String>>read(third, "$.items[*].occurred_at"))
        .containsExactly("2026-12-01T00:00:00Z");
    assertThat(JsonPath.<String>read(third, "$.next_cursor")).isNull();

    String window =
        page("?actor_account_id=" + actor + "&from=2026-12-01T00:00:01Z&to=2026-12-01T00:00:03Z");
    assertThat(JsonPath.<List<String>>read(window, "$.items[*].occurred_at"))
        .containsExactly("2026-12-01T00:00:02Z", "2026-12-01T00:00:01Z");
  }

  @Test
  void readingNeedsTheReadRole() throws Exception {
    assertThat(get("/v1/audit-events", null).statusCode()).isEqualTo(401);
    HttpResponse<String> denied = get("/v1/audit-events", staffToken(false));
    assertThat(denied.statusCode()).isEqualTo(403);
    assertThat(denied.headers().firstValue("Content-Type")).hasValue("application/problem+json");
  }

  @Test
  void refusesABadLimitOrCursor() throws Exception {
    HttpResponse<String> limit = get("/v1/audit-events?limit=500", staffToken(true));
    assertThat(limit.statusCode()).isEqualTo(400);
    assertThat(JsonPath.<String>read(limit.body(), "$.code")).isEqualTo("VALIDATION_FAILED");
    HttpResponse<String> cursor = get("/v1/audit-events?cursor=not-a-cursor", staffToken(true));
    assertThat(cursor.statusCode()).isEqualTo(400);
    assertThat(JsonPath.<String>read(cursor.body(), "$.code")).isEqualTo("INVALID_CURSOR");
  }

  @Test
  void refusesFiltersNoRecordCouldMatch() throws Exception {
    String farCursor =
        Base64.getUrlEncoder()
            .withoutPadding()
            .encodeToString(("+1000000000-12-31T23:59:59Z|" + Ids.newId()).getBytes());
    for (String query :
        List.of(
            "action=%00",
            "action=Not%20a%20code",
            "target_type=a%00",
            "target_id=%00",
            "target_id=" + "x".repeat(201),
            "from=-1000000000-01-01T00:00:00Z",
            "to=%2B1000000000-12-31T00:00:00Z",
            "cursor=" + farCursor,
            "action=%F0%28")) {
      HttpResponse<String> response = get("/v1/audit-events?" + query, staffToken(true));
      assertThat(response.statusCode()).as(query).isEqualTo(400);
      assertThat(response.headers().firstValue("Content-Type"))
          .hasValue("application/problem+json");
    }
  }

  @Test
  void theDatabaseRefusesToChangeOrRemoveARecord() throws Exception {
    UUID tenant = Ids.newId();
    UUID eventId = publish("support.access.granted", Ids.newId(), tenant, null, Instant.now());
    awaitPage("?tenant_id=" + tenant, 1);

    assertThatThrownBy(() ->
            jdbc.sql("update audit_records set action = 'support.access.hidden' where id = ?")
                .param(eventId)
                .update())
        .hasMessageContaining("append-only");
    assertThatThrownBy(
            () -> jdbc.sql("delete from audit_records where id = ?").param(eventId).update())
        .hasMessageContaining("append-only");
    assertThatThrownBy(() -> jdbc.sql("truncate audit_records").update())
        .hasMessageContaining("append-only");
  }

  private String page(String query) throws Exception {
    HttpResponse<String> response = get("/v1/audit-events" + query, staffToken(true));
    assertThat(response.statusCode()).as(response.body()).isEqualTo(200);
    return response.body();
  }

  private String awaitPage(String query, int expected) {
    String[] body = new String[1];
    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> {
          body[0] = page(query);
          assertThat(JsonPath.<List<Object>>read(body[0], "$.items")).hasSize(expected);
        });
    return body[0];
  }
}

package org.bibliotheca.users;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.users.v1.Events.AccountDeleted;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.users.application.Deletions;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Account deletion: 30 days to change one's mind, then erasure (ACC-07). */
class DeletionTest extends IntegrationTest {

  static final ObjectMapper JSON = new ObjectMapper();

  @Autowired Deletions deletions;
  @Autowired JdbcTemplate jdbc;

  @AfterEach
  void reset() {
    CLOCK.reset();
  }

  @Test
  void aRequestWaits30DaysAndAskingAgainChangesNothing() throws Exception {
    UUID account = person("Leaving Soon");

    HttpResponse<String> asked = call("POST", "/v1/me/deletion", account, null);
    assertThat(asked.statusCode()).isEqualTo(202);
    Instant requested = Instant.parse(json(asked).get("requested_at").asString());
    Instant erase = Instant.parse(json(asked).get("erase_at").asString());
    assertThat(Duration.between(requested, erase)).isEqualTo(Duration.ofDays(30));

    JsonNode again = json(call("POST", "/v1/me/deletion", account, null));
    assertThat(again.get("erase_at").asString()).isEqualTo(json(asked).get("erase_at").asString());
    assertThat(json(call("GET", "/v1/me", account, null)).get("status").asString())
        .isEqualTo("being_deleted");
    assertThat(
            seen(
                "audit.action.recorded.v1",
                b -> audited(b, "users.account.deletion-requested", account)))
        .isTrue();
  }

  @Test
  void cancellingRestoresTheAccountAsItWas() throws Exception {
    UUID account = person("Changed My Mind");
    call("POST", "/v1/me/deletion", account, null);

    assertThat(call("DELETE", "/v1/me/deletion", account, null).statusCode()).isEqualTo(204);
    assertThat(json(call("GET", "/v1/me", account, null)).get("status").asString())
        .isEqualTo("active");
    assertThat(code(call("GET", "/v1/me/deletion", account, null)))
        .isEqualTo("NO_DELETION_PENDING");
    assertThat(code(call("DELETE", "/v1/me/deletion", account, null)))
        .isEqualTo("NO_DELETION_PENDING");

    CLOCK.advance(Duration.ofDays(31));
    deletions.sweep();
    assertThat(json(call("GET", "/v1/me", account, null)).get("display_name").asString())
        .isEqualTo("Changed My Mind");
  }

  @Test
  void aSuspendedAccountStaysSuspendedAfterACancel() throws Exception {
    UUID account = person("Suspended");
    jdbc.update("update accounts set status = 'suspended' where id = ?", account);

    call("POST", "/v1/me/deletion", account, null);
    call("DELETE", "/v1/me/deletion", account, null);

    assertThat(json(call("GET", "/v1/me", account, null)).get("status").asString())
        .isEqualTo("suspended");
  }

  @Test
  void afterTheWaitThePersonIsErasedAndEveryServiceIsTold() throws Exception {
    UUID account = person("Gone Soon");
    UUID staying = person("Staying");
    call("POST", "/v1/me/deletion", account, null);

    CLOCK.advance(Duration.ofDays(29));
    deletions.sweep();
    assertThat(status(account)).as("not yet").isEqualTo("being_deleted");

    CLOCK.advance(Duration.ofDays(2));
    deletions.sweep();
    assertThat(status(account)).isEqualTo("deleted");
    assertThat(
            jdbc.queryForObject(
                "select count(*) from profiles where account_id = ?", Integer.class, account))
        .isZero();
    assertThat(code(call("GET", "/v1/me", account, null))).isEqualTo("ACCOUNT_DELETED");
    assertThat(status(staying)).isEqualTo("active");
    assertThat(
            seen(
                "users.account.deleted.v1",
                b -> {
                  try {
                    return AccountDeleted.parseFrom(b).getAccountId().equals(account.toString());
                  } catch (Exception e) {
                    return false;
                  }
                }))
        .isTrue();
    assertThat(seen("audit.action.recorded.v1", b -> audited(b, "users.account.erased", account)))
        .isTrue();
  }

  @Test
  void needsAToken() throws Exception {
    assertThat(call("POST", "/v1/me/deletion", null, null).statusCode()).isEqualTo(401);
  }

  private UUID person(String name) throws Exception {
    UUID account = Ids.newId();
    call("PATCH", "/v1/me", account, "{\"display_name\":\"" + name + "\"}");
    return account;
  }

  private String status(UUID account) {
    return jdbc.queryForObject("select status from accounts where id = ?", String.class, account);
  }

  private static boolean audited(byte[] bytes, String action, UUID account) {
    try {
      ActionRecorded e = ActionRecorded.parseFrom(bytes);
      return e.getAction().equals(action) && e.getTarget().getId().equals(account.toString());
    } catch (Exception e) {
      return false;
    }
  }

  private static String code(HttpResponse<String> response) {
    return json(response).get("code").asString();
  }

  private static JsonNode json(HttpResponse<String> response) {
    return JSON.readTree(response.body());
  }
}

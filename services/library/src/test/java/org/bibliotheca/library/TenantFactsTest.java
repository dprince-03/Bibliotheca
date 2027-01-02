package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.library.v1.Events.TenantChanged;
import com.google.protobuf.InvalidProtocolBufferException;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;

/** What other services hear and may ask. */
class TenantFactsTest extends IntegrationTest {

  @Test
  void otherServicesReadRulesPlanAndBranches() throws Exception {
    UUID tenant = approved("library", "Facts", branch("Main", 6.5, 3.3));
    Person owner = Person.staff(tenant, "library_owner");
    String path = "/v1/internal/tenants/" + tenant;
    Answer first = callAs("borrow", "GET", path);
    assertThat(first.status()).isEqualTo(200);
    assertThat(first.text("type")).isEqualTo("library");
    assertThat(first.body().path("loan_rules").path("loan_days").asInt()).isEqualTo(14);
    assertThat(first.body().path("loan_rules").path("is_default").asBoolean()).isTrue();
    assertThat(first.body().path("plan").isNull()).isTrue();

    call("PUT", "/v1/plans/current", owner, "{\"plan\": \"community\"}");
    call(
        "PUT",
        "/v1/loan-rules",
        owner,
        "{\"loan_days\": 7, \"max_loans\": 2, \"max_renewals\": 0, \"collect_days\": 1,"
            + " \"fines_enabled\": false}",
        "If-Match",
        "\"0\"");
    Answer changed = callAs("membership", "GET", path);
    assertThat(changed.body().path("loan_rules").path("loan_days").asInt()).isEqualTo(7);
    assertThat(changed.body().path("plan").path("status").asString()).isEqualTo("active");

    String branch =
        call("GET", "/v1/branches", owner, null).body().path("items").path(0).path("id").asString();
    assertThat(callAs("borrow", "GET", path + "/branches/" + branch).text("name"))
        .isEqualTo("Main");
    UUID other = approved("library", "Other", branch("Other", 6.5, 3.3));
    assertThat(
            callAs("borrow", "GET", "/v1/internal/tenants/" + other + "/branches/" + branch)
                .status())
        .isEqualTo(404);
  }

  @Test
  void onlyApprovedOnesAndOnlyForServices() throws Exception {
    Person owner = Person.reader();
    String id = submitted(owner, "school", "Waiting", branch("A", 6.5, 3.3));
    String waiting = call("GET", "/v1/applications/" + id, owner, null).text("tenant_id");
    assertThat(callAs("borrow", "GET", "/v1/internal/tenants/" + waiting).status()).isEqualTo(404);
    assertThat(callAs("borrow", "GET", "/v1/internal/tenants/" + Ids.newId()).status())
        .isEqualTo(404);
    assertThat(callAs("email", "GET", "/v1/internal/tenants/" + waiting).status()).isEqualTo(401);
    assertThat(call("GET", "/v1/internal/tenants/" + waiting, owner, null).status()).isEqualTo(401);
  }

  @Test
  void searchHearsOfEveryChangePeopleCanSee() {
    UUID tenant = approved("library", "Heard", branch("Main", 6.5, 3.3));
    Person owner = Person.staff(tenant, "library_owner");
    String added = call("POST", "/v1/branches", owner, branch("Second", 6.6, 3.4)).text("id");
    call("DELETE", "/v1/branches/" + added, owner, null);
    int[] heard = {0};
    assertThat(seen("library.tenant.changed.v1", m -> of(m, tenant) && ++heard[0] == 3)).isTrue();
  }

  private static boolean of(byte[] message, UUID tenant) {
    try {
      return TenantChanged.parseFrom(message).getTenantId().equals(tenant.toString());
    } catch (InvalidProtocolBufferException e) {
      throw new IllegalStateException(e);
    }
  }
}

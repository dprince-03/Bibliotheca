package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;

import bibliotheca.library.v1.Events.PlanChanged;
import com.google.protobuf.InvalidProtocolBufferException;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** What an approved organisation's staff manage: branches, loan rules and the plan. */
class OrganisationTest extends IntegrationTest {

  private static final String RULES =
      """
      {"loan_days": 21, "max_loans": 3, "max_renewals": 1, "collect_days": 2,
       "fines_enabled": true, "fine_per_day": {"amount_minor": 5000, "currency": "NGN"}}\
      """;

  @Test
  void managersOpenChangeAndCloseBranches() {
    UUID tenant = approved("library", "Branches", branch("First", 6.5, 3.3));
    Person manager = Person.staff(tenant, "manager");
    Answer made = call("POST", "/v1/branches", manager, branch("Second", 6.6, 3.4));
    assertThat(made.status()).isEqualTo(201);
    String path = "/v1/branches/" + made.text("id");
    assertThat(made.raw().headers().firstValue("Location")).contains(path);

    Answer changed =
        call("PUT", path, manager, branch("Renamed", 6.6, 3.4), "If-Match", made.etag());
    assertThat(changed.text("name")).isEqualTo("Renamed");
    assertThat(
            call("PUT", path, manager, branch("Late", 6.6, 3.4), "If-Match", made.etag()).status())
        .isEqualTo(412);
    assertThat(call("PUT", path, manager, branch("Late", 6.6, 3.4)).status()).isEqualTo(428);

    Answer page = call("GET", "/v1/branches?limit=1", manager, null);
    assertThat(page.body().path("items").get(0).path("name").asString()).isEqualTo("First");
    Answer rest =
        call("GET", "/v1/branches?limit=1&cursor=" + page.text("next_cursor"), manager, null);
    assertThat(rest.body().path("items").get(0).path("name").asString()).isEqualTo("Renamed");
    assertThat(rest.text("next_cursor")).isNull();

    assertThat(call("DELETE", path, manager, null).status()).isEqualTo(204);
    assertThat(call("GET", path, manager, null).status()).isEqualTo(404);
    assertThat(call("DELETE", path, manager, null).status()).isEqualTo(404);
    String last = page.body().path("items").get(0).path("id").asString();
    assertThat(call("DELETE", "/v1/branches/" + last, manager, null).text("code"))
        .isEqualTo("LAST_BRANCH");
  }

  @Test
  void twoClosedAtOnceNeverLeaveNone() throws Exception {
    UUID tenant = approved("library", "Race", branch("A", 6.5, 3.3), branch("B", 6.5, 3.3));
    Person owner = Person.staff(tenant, "library_owner");
    var items = call("GET", "/v1/branches", owner, null).body().path("items");
    List<Integer> closed =
        ApplicationsTest.atOnce(
            2,
            i ->
                call("DELETE", "/v1/branches/" + items.get(i).path("id").asString(), owner, null)
                    .status());
    assertThat(closed).containsExactlyInAnyOrder(204, 422);
  }

  @Test
  void oneTenantNeverReachesAnother() {
    UUID mine = approved("library", "Mine", branch("A", 6.5, 3.3));
    UUID theirs = approved("library", "Theirs", branch("B", 6.5, 3.3));
    Person them = Person.staff(theirs, "library_owner");
    String branch =
        "/v1/branches/"
            + call("GET", "/v1/branches", them, null)
                .body()
                .path("items")
                .get(0)
                .path("id")
                .asString();
    Person me = Person.staff(mine, "library_owner");
    assertThat(call("GET", branch, me, null).status()).isEqualTo(404);
    assertThat(call("PUT", branch, me, branch("X", 6.5, 3.3), "If-Match", "\"1\"").status())
        .isEqualTo(404);
    assertThat(call("DELETE", branch, me, null).status()).isEqualTo(404);
    assertThat(call("GET", "/v1/branches", me, null).body().path("items")).hasSize(1);
  }

  @Test
  void rolesLimitWhatStaffCanDo() {
    UUID tenant = approved("library", "Roles", branch("A", 6.5, 3.3));
    Person librarian = Person.staff(tenant, "librarian");
    Person manager = Person.staff(tenant, "manager");
    assertThat(call("GET", "/v1/branches", librarian, null).status()).isEqualTo(200);
    assertThat(call("GET", "/v1/loan-rules", librarian, null).status()).isEqualTo(200);
    assertThat(call("POST", "/v1/branches", librarian, branch("B", 1, 1)).status()).isEqualTo(403);
    assertThat(call("PUT", "/v1/loan-rules", librarian, RULES, "If-Match", "\"0\"").status())
        .isEqualTo(403);
    assertThat(call("PUT", "/v1/plans/current", manager, "{\"plan\": \"community\"}").status())
        .isEqualTo(403);
    for (Person none :
        List.of(
            Person.reader(),
            new Person(Ids.newId(), null, List.of("library_owner"), true),
            Person.staff(tenant, "author_owner"))) {
      for (String path : List.of("/v1/branches", "/v1/loan-rules", "/v1/plans/current")) {
        assertThat(call("GET", path, none, null).status()).as(path).isEqualTo(403);
      }
    }
    assertThat(call("GET", "/v1/branches", null, null).status()).isEqualTo(401);
  }

  @Test
  void loanRulesStartFromTheDefaults() throws Exception {
    Person owner =
        Person.staff(approved("library", "Rules", branch("A", 6.5, 3.3)), "library_owner");
    Answer first = call("GET", "/v1/loan-rules", owner, null);
    assertThat(first.body().path("loan_days").asInt()).isEqualTo(14);
    assertThat(first.body().path("max_loans").asInt()).isEqualTo(5);
    assertThat(first.body().path("max_renewals").asInt()).isEqualTo(2);
    assertThat(first.body().path("collect_days").asInt()).isEqualTo(3);
    assertThat(first.body().path("is_default").asBoolean()).isTrue();

    assertThat(
            ApplicationsTest.atOnce(
                4,
                i ->
                    call("PUT", "/v1/loan-rules", owner, RULES, "If-Match", first.etag()).status()))
        .containsOnlyOnce(200)
        .containsOnly(200, 412);
    Answer saved = call("GET", "/v1/loan-rules", owner, null);
    assertThat(saved.body().path("fine_per_day").path("amount_minor").asLong()).isEqualTo(5000);
    assertThat(saved.body().path("is_default").asBoolean()).isFalse();
    assertThat(call("PUT", "/v1/loan-rules", owner, RULES, "If-Match", saved.etag()).status())
        .isEqualTo(200);
  }

  @ParameterizedTest
  @CsvSource({
    "loan_days, 0, LOAN_DAYS_INVALID",
    "loan_days, null, LOAN_DAYS_INVALID",
    "max_loans, 101, MAX_LOANS_INVALID",
    "max_renewals, -1, MAX_RENEWALS_INVALID",
    "collect_days, 31, COLLECT_DAYS_INVALID",
    "fine_per_day, null, FINE_REQUIRED",
    "loan_days, 99999999999, BAD_REQUEST",
  })
  void badLoanRulesAreRefused(String field, String value, String code) {
    Person owner = Person.staff(approved("library", "Bad", branch("A", 6.5, 3.3)), "library_owner");
    String body =
        field.equals("fine_per_day")
            ? RULES.replaceAll("\\{\"amount_minor.*?}", value)
            : RULES.replaceAll("\"" + field + "\": \\d+", "\"" + field + "\": " + value);
    Answer answer = call("PUT", "/v1/loan-rules", owner, body, "If-Match", "\"0\"");
    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.text("code")).isEqualTo(code);
    for (String fine :
        List.of(
            "{\"amount_minor\": 0, \"currency\": \"NGN\"}",
            "{\"amount_minor\": 5, \"currency\": \"XQX\"}",
            "{\"amount_minor\": 5}")) {
      assertThat(
              call(
                      "PUT",
                      "/v1/loan-rules",
                      owner,
                      RULES.replaceAll("\\{\"amount_minor.*?}", fine),
                      "If-Match",
                      "\"0\"")
                  .text("code"))
          .isEqualTo("FINE_INVALID");
    }
  }

  @Test
  void theFreePlanStartsAtOnceAndOthersNeedPayment() {
    UUID tenant = approved("library", "Plans", branch("A", 6.5, 3.3));
    Person owner = Person.staff(tenant, "library_owner");
    assertThat(call("GET", "/v1/plans", owner, null).body().path("items")).hasSize(4);
    assertThat(call("GET", "/v1/plans/current", owner, null).text("code")).isEqualTo("NO_PLAN");
    assertThat(call("PUT", "/v1/plans/current", owner, "{\"plan\": \"growth\"}").text("code"))
        .isEqualTo("PLAN_NEEDS_PAYMENT");
    assertThat(call("PUT", "/v1/plans/current", owner, "{\"plan\": \"gold\"}").status())
        .isEqualTo(400);
    Answer chosen = call("PUT", "/v1/plans/current", owner, "{\"plan\": \"community\"}");
    assertThat(chosen.text("status")).isEqualTo("active");
    assertThat(call("PUT", "/v1/plans/current", owner, "{\"plan\": \"community\"}").status())
        .isEqualTo(200);
    assertThat(
            seen(
                "library.plan.changed.v1",
                bytes -> {
                  try {
                    PlanChanged e = PlanChanged.parseFrom(bytes);
                    return e.getTenantId().equals(tenant.toString())
                        && e.getPlan().equals("community")
                        && e.getStatus().equals("active");
                  } catch (InvalidProtocolBufferException ex) {
                    throw new IllegalStateException(ex);
                  }
                }))
        .isTrue();

    Person school =
        Person.staff(approved("school", "School", branch("A", 6.5, 3.3)), "school_admin");
    assertThat(call("PUT", "/v1/plans/current", school, "{\"plan\": \"community\"}").text("code"))
        .isEqualTo("PLAN_NOT_FOR_SCHOOLS");
  }
}

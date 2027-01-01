package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.library.v1.Events.ApplicationDecided;
import bibliotheca.users.v1.Events.AccountDeleted;
import com.google.protobuf.InvalidProtocolBufferException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Registering a library (LIB-01) and deciding it (LIB-02). */
class ApplicationsTest extends IntegrationTest {

  private static final String REJECT =
      """
      {"decision": "rejected", "reason_code": "NOT_GENUINE", "reason": "No such registration."}\
      """;
  private static final String ASK =
      """
      {"decision": "needs_information", "reason_code": "DOCUMENTS_UNREADABLE",
       "reason": "Page 2 is blurred.\\nPlease scan it again."}\
      """;

  @Test
  void aLibraryIsRegisteredAskedForMoreAndApproved() {
    Person owner = Person.reader();
    Person reviewer = Person.reviewer();

    Answer draft =
        call(
            "POST",
            "/v1/applications",
            owner,
            "{\"type\": \"library\", \"name\": \" Ikeja Library \", \"country\": \"NG\"}");
    assertThat(draft.status()).isEqualTo(201);
    assertThat(draft.text("status")).isEqualTo("draft");
    assertThat(draft.text("name")).isEqualTo("Ikeja Library");
    String path = "/v1/applications/" + draft.text("id");
    assertThat(draft.raw().headers().firstValue("Location")).contains(path);

    // Not complete yet, and staff do not see drafts.
    Answer early = call("POST", path + "/submission", owner, null);
    assertThat(early.status()).isEqualTo(422);
    assertThat(early.text("code")).isEqualTo("APPLICATION_INCOMPLETE");
    assertThat(call("GET", path, reviewer, null).status()).isEqualTo(404);

    Answer saved =
        call(
            "PUT",
            path,
            owner,
            form(null, "Ikeja Library", branch("Main", 6.6018, 3.3515)),
            "If-Match",
            draft.etag());
    assertThat(saved.status()).isEqualTo(200);
    assertThat(saved.body().path("branches").get(0).path("location").path("latitude").asDouble())
        .isEqualTo(6.6018);
    assertThat(call("POST", path + "/submission", owner, null).text("status"))
        .isEqualTo("submitted");

    Answer taken = call("POST", path + "/review", reviewer, null);
    assertThat(taken.text("status")).isEqualTo("in_review");
    assertThat(taken.text("reviewer_account_id")).isEqualTo(reviewer.account().toString());
    assertThat(call("POST", path + "/review", reviewer, null).status()).isEqualTo(200);
    assertThat(call("POST", path + "/review", Person.reviewer(), null).text("code"))
        .isEqualTo("REVIEW_TAKEN");

    assertThat(call("POST", path + "/decisions", reviewer, ASK).status()).isEqualTo(201);
    Answer asked = call("GET", path, owner, null);
    assertThat(asked.text("status")).isEqualTo("needs_information");
    assertThat(asked.body().path("last_decision").path("reason").asString()).contains("blurred");
    assertThat(asked.body().path("reviewer_account_id").isNull()).isTrue();

    assertThat(call("POST", path + "/submission", owner, null).status()).isEqualTo(200);
    Answer approved = call("POST", path + "/decisions", reviewer, "{\"decision\": \"approved\"}");
    assertThat(approved.status()).isEqualTo(201);
    assertThat(approved.text("status")).isEqualTo("approved");

    String tenant = draft.text("tenant_id");
    assertThat(
            seen(
                "library.application.decided.v1",
                bytes -> {
                  ApplicationDecided e = decided(bytes);
                  return e.getTenantId().equals(tenant)
                      && e.getDecision().equals("approved")
                      && e.getTenantType().equals("library")
                      && e.getEnvelope().getTenantId().equals(tenant)
                      && e.getOwnerAccountId().equals(owner.account().toString());
                }))
        .isTrue();
    assertThat(
            seen(
                "audit.action.recorded.v1",
                bytes -> {
                  ActionRecorded e = action(bytes);
                  return e.getTarget().getId().equals(draft.text("id"))
                      && e.getAction().equals("library.application.information-requested")
                      && e.getReasonCode().equals("DOCUMENTS_UNREADABLE")
                      && e.getActor().getAccountId().equals(reviewer.account().toString())
                      && !e.toString().contains("blurred");
                }))
        .isTrue();
  }

  @Test
  void aDecidedApplicationCannotBeDecidedOrChangedAgain() {
    Person owner = Person.reader();
    String path =
        "/v1/applications/" + submitted(owner, "library", "Gone", branch("Main", 6.5, 3.3));
    Answer rejected = call("POST", path + "/decisions", Person.reviewer(), REJECT);
    assertThat(rejected.status()).isEqualTo(201);

    assertThat(call("POST", path + "/decisions", Person.reviewer(), REJECT).text("code"))
        .isEqualTo("APPLICATION_NOT_WAITING");
    Answer change = call("PUT", path, owner, form(null, "New"), "If-Match", rejected.etag());
    assertThat(change.status()).isEqualTo(409);
    assertThat(call("POST", path + "/submission", owner, null).status()).isEqualTo(409);
    assertThat(call("DELETE", path, owner, null).status()).isEqualTo(409);
  }

  @Test
  void onlyStaffDecideAndNeverTheirOwn() {
    Person both = Person.reviewer();
    String own = "/v1/applications/" + submitted(both, "library", "Mine", branch("A", 6.5, 3.3));
    assertThat(call("POST", own + "/decisions", both, "{\"decision\": \"approved\"}").text("code"))
        .isEqualTo("OWN_APPLICATION");

    Person owner = Person.reader();
    String path = "/v1/applications/" + submitted(owner, "library", "X", branch("A", 6.5, 3.3));
    for (Person other :
        List.of(owner, Person.reader(), Person.staff(Ids.newId(), "library_owner"))) {
      assertThat(call("POST", path + "/decisions", other, "{\"decision\": \"approved\"}").status())
          .isEqualTo(403);
      assertThat(call("POST", path + "/review", other, null).status()).isEqualTo(403);
      assertThat(call("GET", "/v1/applications/queue", other, null).status()).isEqualTo(403);
    }
    assertThat(call("GET", "/v1/applications", null, null).status()).isEqualTo(401);
  }

  @Test
  void nobodyElseSeesOrTouchesAnApplication() {
    Person owner = Person.reader();
    Answer draft = call("POST", "/v1/applications", owner, form("library", "Private"));
    String path = "/v1/applications/" + draft.text("id");
    Person other = Person.reader();
    assertThat(call("GET", path, other, null).status()).isEqualTo(404);
    assertThat(call("PUT", path, other, form(null, "Taken"), "If-Match", draft.etag()).status())
        .isEqualTo(404);
    assertThat(call("DELETE", path, other, null).status()).isEqualTo(404);
    assertThat(call("POST", path + "/submission", other, null).status()).isEqualTo(404);
    assertThat(call("GET", "/v1/applications", other, null).body().path("items")).isEmpty();
    assertThat(call("GET", "/v1/applications", owner, null).body().path("items")).hasSize(1);
    assertThat(call("DELETE", path, owner, null).status()).isEqualTo(204);
    assertThat(call("GET", path, owner, null).status()).isEqualTo(404);
  }

  @Test
  void anOldVersionCannotOverwriteANewOne() {
    Person owner = Person.reader();
    Answer draft = call("POST", "/v1/applications", owner, form("library", "One"));
    String path = "/v1/applications/" + draft.text("id");
    assertThat(call("PUT", path, owner, form(null, "Two"), "If-Match", draft.etag()).status())
        .isEqualTo(200);
    Answer stale = call("PUT", path, owner, form(null, "Three"), "If-Match", draft.etag());
    assertThat(stale.status()).isEqualTo(412);
    assertThat(stale.text("code")).isEqualTo("PRECONDITION_FAILED");
    assertThat(call("PUT", path, owner, form(null, "Three")).status()).isEqualTo(428);
  }

  @Test
  void anUnverifiedAddressCannotSubmit() {
    Person owner = new Person(Ids.newId(), null, List.of(), false);
    Answer draft =
        call("POST", "/v1/applications", owner, form("library", "One", branch("Main", 6.5, 3.3)));
    Answer sent = call("POST", "/v1/applications/" + draft.text("id") + "/submission", owner, null);
    assertThat(sent.status()).isEqualTo(403);
    assertThat(sent.text("code")).isEqualTo("EMAIL_NOT_VERIFIED");
  }

  @ParameterizedTest
  @CsvSource(
      delimiter = '|',
      quoteCharacter = '`',
      value = {
        "{\"type\": \"shop\", \"name\": \"A\", \"country\": \"NG\"} | TYPE_INVALID",
        "{\"type\": \"library\", \"name\": \" \", \"country\": \"NG\"} | NAME_INVALID",
        "{\"type\": \"library\", \"name\": \"A\\u202eB\", \"country\": \"NG\"} | NAME_INVALID",
        "{\"type\": \"library\", \"name\": \"A\\u0000B\", \"country\": \"NG\"} | NAME_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"Nigeria\"} | COUNTRY_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"branches\": [null]} | BRANCHES_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"branches\": [{\"name\": \"B\", \"location\": {\"latitude\": 91, \"longitude\": 0}}]} | LOCATION_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"branches\": [{\"name\": \"B\", \"location\": {\"latitude\": 9}}]} | LOCATION_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"branches\": [{\"name\": \"B\", \"opening_hours\": {\"funday\": []}}]} | OPENING_HOURS_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"branches\": [{\"name\": \"B\", \"opening_hours\": {\"monday\": [{\"opens\": \"17:00\", \"closes\": \"09:00\"}]}}]} | OPENING_HOURS_INVALID",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"status\": \"approved\"} | BAD_REQUEST",
        "{\"type\": \"library\", \"name\": \"A\", \"country\": \"NG\", \"document_file_ids\": [\"x\"]} | BAD_REQUEST",
        "[] | BAD_REQUEST",
      })
  void badFormsAreRefused(String body, String code) {
    Answer answer = call("POST", "/v1/applications", Person.reader(), body);
    assertThat(answer.status()).isEqualTo(400);
    assertThat(answer.text("code")).isEqualTo(code);
  }

  @Test
  void aRejectionNeedsAReason() {
    String path =
        "/v1/applications/"
            + submitted(Person.reader(), "library", "R", branch("Main", 6.5, 3.3))
            + "/decisions";
    Person reviewer = Person.reviewer();
    assertThat(call("POST", path, reviewer, "{\"decision\": \"rejected\"}").text("code"))
        .isEqualTo("REASON_CODE_REQUIRED");
    assertThat(
            call(
                    "POST",
                    path,
                    reviewer,
                    "{\"decision\": \"rejected\", \"reason_code\": \"OTHER\", \"reason\": \" \"}")
                .text("code"))
        .isEqualTo("REASON_REQUIRED");
    assertThat(call("POST", path, reviewer, "{\"decision\": \"maybe\"}").text("code"))
        .isEqualTo("DECISION_INVALID");
    assertThat(call("POST", path, reviewer, "{}").status()).isEqualTo(400);
  }

  @Test
  void oneDecisionWinsWhenTwoAreMadeAtOnce() throws Exception {
    String path =
        "/v1/applications/"
            + submitted(Person.reader(), "library", "Race", branch("Main", 6.5, 3.3))
            + "/decisions";
    assertThat(
            atOnce(
                8,
                i ->
                    call(
                            "POST",
                            path,
                            Person.reviewer(),
                            i % 2 == 0 ? REJECT : "{\"decision\": \"approved\"}")
                        .status()))
        .containsOnlyOnce(201)
        .containsOnly(201, 409);
  }

  @Test
  void aPersonHasAtMostFiveUndecided() throws Exception {
    Person owner = Person.reader();
    List<Integer> made =
        atOnce(10, i -> call("POST", "/v1/applications", owner, form("library", "L")).status());
    assertThat(made).filteredOn(s -> s == 201).hasSize(5);
    assertThat(made).filteredOn(s -> s == 422).hasSize(5);
  }

  @Test
  void theQueueIsInOrderAndPaged() {
    Person reviewer = Person.reviewer();
    List<String> mine = new ArrayList<>();
    for (int i = 0; i < 3; i++) {
      mine.add(submitted(Person.reader(), "school", "Q" + i, branch("Main", 6.5, 3.3)));
    }
    List<String> all = new ArrayList<>();
    String next = "";
    do {
      Answer page =
          call("GET", "/v1/applications/queue?status=submitted&limit=2" + next, reviewer, null);
      assertThat(page.status()).isEqualTo(200);
      page.body().path("items").forEach(item -> all.add(item.path("id").asString()));
      next = page.text("next_cursor") == null ? null : "&cursor=" + page.text("next_cursor");
    } while (next != null);
    assertThat(all).doesNotHaveDuplicates().containsSubsequence(mine);
    for (String bad :
        List.of("cursor=x", "cursor=eHx5", "status=draftish", "limit=0", "limit=201")) {
      assertThat(call("GET", "/v1/applications/queue?" + bad, reviewer, null).status())
          .isEqualTo(400);
    }
    assertThat(
            call("GET", "/v1/applications/queue?status=draft", reviewer, null).body().path("items"))
        .isEmpty();
  }

  @Test
  void anErasedAccountLeavesNoUnapprovedApplication() {
    Person owner = Person.reader();
    String draft =
        "/v1/applications/"
            + call("POST", "/v1/applications", owner, form("library", "Draft")).text("id");
    String sent = "/v1/applications/" + submitted(owner, "library", "Sent", branch("A", 6.5, 3.3));
    String kept = "/v1/applications/" + submitted(owner, "library", "Kept", branch("A", 6.5, 3.3));
    Person reviewer = Person.reviewer();
    call("POST", kept + "/decisions", reviewer, "{\"decision\": \"approved\"}");

    AccountDeleted event =
        AccountDeleted.newBuilder()
            .setEnvelope(envelope("users"))
            .setAccountId(owner.account().toString())
            .build();
    publish("users.account.deleted.v1", owner.account().toString(), new byte[] {1, 2, 3});
    publish("users.account.deleted.v1", owner.account().toString(), event.toByteArray());

    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> {
          assertThat(call("GET", draft, owner, null).status()).isEqualTo(404);
          assertThat(call("GET", sent, reviewer, null).status()).isEqualTo(404);
        });
    assertThat(call("GET", kept, reviewer, null).status()).isEqualTo(200);
  }

  interface Numbered<T> {
    T run(int i) throws Exception;
  }

  static <T> List<T> atOnce(int times, Numbered<T> work) throws Exception {
    try (ExecutorService pool = Executors.newFixedThreadPool(times)) {
      List<Callable<T>> all = new ArrayList<>();
      for (int i = 0; i < times; i++) {
        int n = i;
        all.add(() -> work.run(n));
      }
      List<T> results = new ArrayList<>();
      for (var f : pool.invokeAll(all)) {
        results.add(f.get());
      }
      return results;
    }
  }

  private static ApplicationDecided decided(byte[] bytes) {
    try {
      return ApplicationDecided.parseFrom(bytes);
    } catch (InvalidProtocolBufferException e) {
      throw new IllegalStateException(e);
    }
  }

  private static ActionRecorded action(byte[] bytes) {
    try {
      return ActionRecorded.parseFrom(bytes);
    } catch (InvalidProtocolBufferException e) {
      throw new IllegalStateException(e);
    }
  }
}

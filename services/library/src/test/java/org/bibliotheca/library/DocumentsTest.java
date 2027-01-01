package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.users.v1.Events.AccountDeleted;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bibliotheca.library.application.Documents;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;

/** Registration documents, which files keeps. */
class DocumentsTest extends IntegrationTest {

  private static final String ASK =
      "{\"decision\": \"needs_information\", \"reason_code\": \"OTHER\", \"reason\": \"More.\"}";

  @Autowired Documents documents;

  @AfterEach
  void putBack() {
    CLOCK.reset();
    FILES.clear();
  }

  private static String formWith(boolean create, UUID... files) {
    return "{%s \"name\": \"Docs\", \"country\": \"NG\", \"branches\": [%s], \"document_file_ids\": [%s]}"
        .formatted(
            create ? "\"type\": \"library\"," : "",
            branch("A", 6.5, 3.3),
            Arrays.stream(files).map(f -> "\"" + f + "\"").collect(Collectors.joining(",")));
  }

  private String draft(Person owner, UUID... files) {
    return "/v1/applications/"
        + call("POST", "/v1/applications", owner, formWith(true, files)).text("id");
  }

  private Answer send(Person owner, String path) {
    return call("POST", path + "/submission", owner, null);
  }

  private void edit(Person owner, String path, UUID... files) {
    String etag = call("GET", path, owner, null).etag();
    assertThat(call("PUT", path, owner, formWith(false, files), "If-Match", etag).status())
        .isEqualTo(200);
  }

  private static boolean deleted(UUID file) {
    return FILE_CALLS.stream().anyMatch(c -> c.startsWith("DELETE " + file));
  }

  private HttpResponse<String> ask(String from, String to, String body) throws Exception {
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
            new JWTClaimsSet.Builder()
                .subject(from)
                .audience(to)
                .expirationTime(new Date(System.currentTimeMillis() + 60_000))
                .build());
    jwt.sign(new RSASSASigner(KEY));
    return http.send(
        HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/v1/internal/file-access-checks"))
            .header("Authorization", "Bearer " + jwt.serialize())
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString(body))
            .build(),
        HttpResponse.BodyHandlers.ofString());
  }

  private boolean mayRead(UUID file, Person person) throws Exception {
    String tenant = person.tenant() == null ? "null" : "\"" + person.tenant() + "\"";
    String roles = person.roles().stream().map(r -> "\"" + r + "\"").toList().toString();
    HttpResponse<String> r =
        ask(
            "files",
            "library",
            "{\"file_id\": \"%s\", \"account_id\": \"%s\", \"tenant_id\": %s, \"roles\": %s}"
                .formatted(file, person.account(), tenant, roles));
    assertThat(r.statusCode()).isEqualTo(200);
    return r.body().equals("{\"allowed\":true}");
  }

  @Test
  void documentsAreClaimedForTheApplicantAndReadByStaff() throws Exception {
    Person owner = Person.reader();
    UUID file = Ids.newId();
    String path = draft(owner, file);
    assertThat(mayRead(file, owner)).as("an ID in a draft proves nothing").isFalse();
    assertThat(send(owner, path).status()).isEqualTo(200);
    assertThat(FILE_CALLS)
        .contains("PUT " + file + "/claim {\"account_id\":\"" + owner.account() + "\"}");

    assertThat(mayRead(file, owner)).isTrue();
    assertThat(mayRead(file, Person.reviewer())).isTrue();
    assertThat(mayRead(file, Person.reader())).isFalse();
    UUID tenant = UUID.fromString(call("GET", path, owner, null).text("tenant_id"));
    assertThat(mayRead(file, Person.staff(tenant, "library_owner"))).isFalse();
    assertThat(mayRead(Ids.newId(), Person.reviewer())).isFalse();
  }

  @Test
  void onlyFilesMayAsk() throws Exception {
    assertThat(ask("books", "library", "{}").statusCode()).isEqualTo(401);
    assertThat(ask("files", "auth", "{}").statusCode()).isEqualTo(401);
    assertThat(ask("files", "library", "{}").statusCode()).isEqualTo(400);
    assertThat(call("POST", "/v1/internal/file-access-checks", Person.reviewer(), "{}").status())
        .isEqualTo(401);
  }

  @Test
  void aFileThatIsNotTheirsOrNotCheckedStopsIt() throws Exception {
    Person owner = Person.reader();
    UUID good = Ids.newId();
    UUID bad = Ids.newId();
    String path = draft(owner, good, bad);
    FILES.put(bad.toString(), 404);
    Answer unknown = send(owner, path);
    assertThat(unknown.status()).isEqualTo(422);
    assertThat(unknown.text("code")).isEqualTo("DOCUMENT_NOT_FOUND");
    assertThat(unknown.text("detail")).contains("Document 2");
    assertThat(mayRead(bad, owner)).as("someone else's file").isFalse();

    FILES.put(bad.toString(), 409);
    assertThat(send(owner, path).text("code")).isEqualTo("DOCUMENT_NOT_READY");
    FILES.put(bad.toString(), 500);
    Answer silent = send(owner, path);
    assertThat(silent.status()).isEqualTo(503);
    assertThat(silent.text("code")).isEqualTo("DOCUMENTS_NOT_CHECKED");
    assertThat(call("GET", path, owner, null).text("status")).isEqualTo("draft");

    // The one that was claimed is still there when they come back days later.
    FILES.put(bad.toString(), 409);
    CLOCK.advance(Duration.ofDays(3));
    documents.deleteUnused();
    assertThat(deleted(good)).isFalse();
    FILES.clear();
    assertThat(send(owner, path).status()).isEqualTo(200);
  }

  @Test
  void documentsNobodyUsesAreDeletedAndOthersNever() {
    Person owner = Person.reader();
    UUID first = Ids.newId();
    UUID second = Ids.newId();
    UUID someoneElses = Ids.newId();
    String path = draft(owner, first, second);
    send(owner, path);
    call("POST", path + "/decisions", Person.reviewer(), ASK);

    // Another application of the same person uses the second one too.
    String other = draft(owner, second);
    send(owner, other);
    edit(owner, path, first, someoneElses);
    edit(owner, path, Ids.newId());
    documents.deleteUnused();
    assertThat(deleted(first)).isTrue();
    assertThat(deleted(second)).as("used in another application").isFalse();
    assertThat(FILE_CALLS).noneMatch(c -> c.contains(someoneElses.toString()));
  }

  @Test
  void aDeletionIsTriedAgainUntilFilesAnswers() {
    Person owner = Person.reader();
    UUID file = Ids.newId();
    String path = draft(owner, file, Ids.newId());
    UUID notReady =
        UUID.fromString(
            call("GET", path, owner, null).body().path("document_file_ids").get(1).asString());
    FILES.put(notReady.toString(), 409);
    send(owner, path); // claims the first, and stays a draft
    assertThat(call("DELETE", path, owner, null).status()).isEqualTo(204);

    FILES.put(file.toString(), 500);
    documents.deleteUnused();
    assertThat(deleted(file)).isFalse();
    FILES.clear();
    documents.deleteUnused();
    assertThat(deleted(file)).as("not yet").isFalse();
    CLOCK.advance(Duration.ofMinutes(2));
    documents.deleteUnused();
    assertThat(deleted(file)).isTrue();
    long calls = FILE_CALLS.stream().filter(c -> c.contains(file.toString())).count();
    documents.deleteUnused();
    assertThat(FILE_CALLS.stream().filter(c -> c.contains(file.toString())).count())
        .isEqualTo(calls);
  }

  @Test
  void anErasedPersonsDocumentsGoButAnApprovedLibrarysStay() {
    Person owner = Person.reader();
    UUID gone = Ids.newId();
    UUID kept = Ids.newId();
    String waiting = draft(owner, gone);
    send(owner, waiting);
    String approved = draft(owner, kept);
    send(owner, approved);
    call("POST", approved + "/decisions", Person.reviewer(), "{\"decision\": \"approved\"}");
    publish(
        "users.account.deleted.v1",
        owner.account().toString(),
        AccountDeleted.newBuilder()
            .setEnvelope(envelope("users"))
            .setAccountId(owner.account().toString())
            .build()
            .toByteArray());
    await()
        .atMost(Duration.ofSeconds(30))
        .untilAsserted(() -> {
          documents.deleteUnused();
          assertThat(deleted(gone)).isTrue();
        });
    assertThat(deleted(kept)).isFalse();
  }

  @Test
  void sendingTwiceAtOnceSendsItOnce() throws Exception {
    Person owner = Person.reader();
    String path = draft(owner, Ids.newId(), Ids.newId(), Ids.newId());
    List<Integer> answers = ApplicationsTest.atOnce(6, i -> send(owner, path).status());
    assertThat(answers).containsOnlyOnce(200).containsOnly(200, 409);
  }
}

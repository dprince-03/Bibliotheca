package org.bibliotheca.files;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Date;
import java.util.UUID;
import org.bibliotheca.files.application.Storage.Area;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

/** Links, and what an owning service does with its files. */
class DownloadsTest extends WorkerTest {

  @Autowired JdbcTemplate jdbc;

  @AfterEach
  void libraryAllows() {
    ownerAnswer = "{\"allowed\": true}";
  }

  private Answer link(Person person, UUID file) {
    return call("POST", "/v1/files/" + file + "/links", person, null);
  }

  private static String serviceToken(String from, String to) throws Exception {
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256).keyID("test").build(),
            new JWTClaimsSet.Builder()
                .subject(from)
                .audience(to)
                .expirationTime(new Date(System.currentTimeMillis() + 60_000))
                .build());
    jwt.sign(new RSASSASigner(KEY));
    return jwt.serialize();
  }

  private HttpResponse<byte[]> internal(String method, String path, String token, String body) {
    return storage(
        HttpRequest.newBuilder(
                URI.create("http://localhost:" + port + "/v1/internal/files/" + path))
            .header("Authorization", "Bearer " + token)
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body)));
  }

  private int claim(UUID file, UUID uploader, String token) {
    return internal("PUT", file + "/claim", token, "{\"account_id\": \"" + uploader + "\"}")
        .statusCode();
  }

  @Test
  void theOwningServiceDecidesAndTheLinkWorks() {
    UUID file = ready(Person.reader());
    Person reviewer = Person.staff(UUID.randomUUID(), "library.review");
    Answer a = link(reviewer, file);
    assertThat(a.status()).isEqualTo(201);
    assertThat(a.raw().headers().firstValue("Cache-Control")).hasValue("no-store");
    String asked = QUESTIONS.getLast();
    assertThat(asked)
        .contains(
            file.toString(),
            reviewer.account().toString(),
            reviewer.tenant().toString(),
            "\"roles\":[\"library.review\"]");
    URI url = URI.create(a.text("url"));
    HttpResponse<byte[]> got = storage(HttpRequest.newBuilder(url));
    assertThat(got.statusCode()).isEqualTo(200);
    assertThat(got.body()).isEqualTo(PDF);
    assertThat(got.headers().firstValue("Content-Disposition"))
        .hasValue("attachment; filename=\"library-document.pdf\"");
    assertThat(got.headers().firstValue("Content-Type")).hasValue("application/pdf");
    assertThat(send(url, "application/pdf", PDF)).as("writing with it").isEqualTo(403);
    assertThat(
            storage(
                    HttpRequest.newBuilder(
                        URI.create(
                            url.toString().replace("X-Amz-Expires=300", "X-Amz-Expires=90000"))))
                .statusCode())
        .as("made longer")
        .isEqualTo(403);
    assertThat(
            jdbc
                .queryForList(
                    "select payload from platform_outbox where message_key = ?",
                    byte[].class,
                    reviewer.tenant().toString())
                .stream()
                .map(b -> new String(b, StandardCharsets.UTF_8)))
        .singleElement()
        .satisfies(e ->
            assertThat(e).contains("files.link.created", file.toString()).doesNotContain("X-Amz"));
  }

  @Test
  void anythingButYesIsNo() {
    Person ada = Person.reader();
    UUID file = ready(ada);
    ownerAnswer = "{\"allowed\": false}";
    assertThat(link(ada, file).status()).as("even the uploader").isEqualTo(404);
    for (String odd : new String[] {"{}", "[]", "", "true", "{\"allowed\": \"true\"}", "<a/>"}) {
      ownerAnswer = odd;
      Answer a = link(ada, file);
      assertThat(a.status()).as(odd).isEqualTo(503);
      assertThat(a.text("code")).isEqualTo("ACCESS_NOT_CHECKED");
    }
    assertThat(link(null, file).status()).isEqualTo(401);
  }

  @Test
  void onlyReadyFilesHaveLinksAndNobodyIsAskedAboutOthers() {
    Person ada = Person.reader();
    UUID checking = uploaded(ada, PDF);
    int before = QUESTIONS.size();
    assertThat(link(ada, checking).status()).isEqualTo(404);
    assertThat(link(ada, UUID.randomUUID()).status()).isEqualTo(404);
    assertThat(QUESTIONS).hasSize(before);
  }

  @Test
  void aServiceClaimsAndDeletesOnlyWhatIsItsOwn() throws Exception {
    Person ada = Person.reader();
    UUID file = ready(ada);
    String library = serviceToken("library", "files");
    assertThat(claim(file, UUID.randomUUID(), library)).as("another uploader").isEqualTo(404);
    assertThat(claim(uploaded(ada, PDF), ada.account(), library)).as("not ready").isEqualTo(409);
    assertThat(claim(file, ada.account(), serviceToken("books", "files"))).isEqualTo(401);
    assertThat(claim(file, ada.account(), serviceToken("library", "auth"))).isEqualTo(401);
    assertThat(claim(file, ada.account(), token(ada))).as("a person").isEqualTo(401);
    assertThat(internal("PUT", file + "/claim", library, "{}").statusCode()).isEqualTo(400);
    assertThat(claim(file, ada.account(), library)).isEqualTo(200);
    assertThat(claim(file, ada.account(), library)).as("again").isEqualTo(200);

    assertThat(call("DELETE", "/v1/uploads/" + file, ada, null).text("code"))
        .isEqualTo("FILE_IN_USE");
    CLOCK.advance(Duration.ofDays(40));
    sweep.clear();
    assertThat(storage.size(Area.DOCUMENTS, file.toString()))
        .as("kept while it is used")
        .isPresent();

    assertThat(internal("DELETE", file.toString(), library, null).statusCode()).isEqualTo(204);
    assertThat(internal("DELETE", file.toString(), library, null).statusCode()).isEqualTo(204);
    assertThat(link(ada, file).status()).isEqualTo(404);
    sweep.clear();
    assertThat(storage.size(Area.DOCUMENTS, file.toString())).isEmpty();
  }
}

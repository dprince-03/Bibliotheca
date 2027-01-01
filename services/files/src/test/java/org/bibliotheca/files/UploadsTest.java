package org.bibliotheca.files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.files.v1.Events.FileBlocked;
import bibliotheca.files.v1.Events.FileReady;
import bibliotheca.files.v1.Jobs.ScanRecordRequested;
import bibliotheca.files.v1.Jobs.ScanRequested;
import bibliotheca.users.v1.Events.AccountDeleted;
import java.net.URI;
import java.net.http.HttpRequest;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.stream.IntStream;
import org.bibliotheca.files.application.Storage;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.application.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** From asking for an upload to a file that is ready or refused. The test is the Rust worker. */
class UploadsTest extends IntegrationTest {

  static final String SCAN = "files.scan.requested.v1";
  static final String ANSWER = "files.scan-record.requested.v1";
  static final String HASH = "ab".repeat(32);

  @Autowired RabbitTemplate rabbit;
  @Autowired Storage storage;
  @Autowired Sweep sweep;

  @AfterEach
  void realTime() {
    CLOCK.reset();
  }

  /** The job for this file, as the worker gets it. */
  ScanRequested job(UUID file) {
    return await().atMost(Duration.ofSeconds(10)).until(() -> nextJob(file), j -> j != null);
  }

  private ScanRequested nextJob(UUID file) throws Exception {
    Message m;
    while ((m = rabbit.receive(SCAN)) != null) {
      ScanRequested job = ScanRequested.parseFrom(m.getBody());
      if (job.getFileId().equals(file.toString())) {
        return job;
      }
    }
    return null;
  }

  void answer(ScanRequested job, boolean clean, String reason) {
    ScanRecordRequested.Builder b =
        ScanRecordRequested.newBuilder()
            .setEnvelope(envelope("files-worker"))
            .setFileId(job.getFileId())
            .setObjectKey(job.getObjectKey())
            .setClean(clean)
            .setSha256(HASH);
    if (reason != null) {
      b.setReasonCode(reason);
    }
    rabbit.send("", ANSWER, new Message(b.build().toByteArray()));
  }

  void awaitStatus(Person person, UUID file, String status) {
    await()
        .atMost(Duration.ofSeconds(10))
        .untilAsserted(() ->
            assertThat(call("GET", "/v1/uploads/" + file, person, null).text("status"))
                .isEqualTo(status));
  }

  @Test
  void aCleanFileBecomesReady() {
    Person ada = Person.reader();
    UUID file = uploaded(ada, PDF);
    ScanRequested job = job(file);
    assertThat(job.getSizeBytes()).isEqualTo(PDF.length);
    assertThat(job.getContentType()).isEqualTo("application/pdf");
    assertThat(storage.size(Area.DOCUMENTS, file.toString())).isEmpty();
    answer(job, true, null);
    answer(job, true, null); // the same answer can come twice
    awaitStatus(ada, file, "ready");
    assertThat(storage.size(Area.DOCUMENTS, file.toString())).hasValue(PDF.length);
    assertThat(
            seen(
                "files.file.ready.v1",
                m -> {
                  try {
                    FileReady e = FileReady.parseFrom(m);
                    return e.getFileId().equals(file.toString())
                        && e.getOwnerService().equals("library");
                  } catch (Exception e) {
                    return false;
                  }
                }))
        .isTrue();
  }

  @Test
  void aRefusedFileIsNeverStored() {
    Person ada = Person.reader();
    UUID file = uploaded(ada, PDF);
    ScanRequested job = job(file);
    answer(job, false, "VIRUS_FOUND");
    awaitStatus(ada, file, "blocked");
    assertThat(call("GET", "/v1/uploads/" + file, ada, null).text("reason_code"))
        .isEqualTo("VIRUS_FOUND");
    answer(job, true, null); // too late to change its mind
    sweep.clear();
    assertThat(storage.size(Area.QUARANTINE, job.getObjectKey())).isEmpty();
    awaitStatus(ada, file, "blocked");
    assertThat(storage.size(Area.DOCUMENTS, file.toString())).isEmpty();
    assertThat(
            seen(
                "files.file.blocked.v1",
                m -> {
                  try {
                    return FileBlocked.parseFrom(m).getFileId().equals(file.toString());
                  } catch (Exception e) {
                    return false;
                  }
                }))
        .isTrue();
  }

  @Test
  void theFileCannotBeSwappedAfterItIsSent() {
    Person ada = Person.reader();
    Ticket t = ticket(ada, PDF.length);
    send(t.url(), "application/pdf", PDF);
    call("POST", "/v1/uploads/" + t.id() + "/completion", ada, null);
    byte[] other = PDF.clone();
    other[10] = 'X';
    send(t.url(), "application/pdf", other); // the link still works, but writes elsewhere
    ScanRequested job = job(t.id());
    assertThat(job.getObjectKey()).doesNotContain("incoming");
    assertThat(call("POST", "/v1/uploads/" + t.id() + "/completion", ada, null).status())
        .isEqualTo(200);
    answer(job, true, null);
    awaitStatus(ada, t.id(), "ready");
    URI link =
        storage
            .downloadLink(
                Area.DOCUMENTS,
                t.id().toString(),
                "application/pdf",
                "a.pdf",
                Duration.ofMinutes(1))
            .url();
    assertThat(storage(HttpRequest.newBuilder(link)).body()).isEqualTo(PDF);
  }

  @Test
  void storageRefusesWhatTheLinkIsNotFor() {
    Person ada = Person.reader();
    Ticket t = ticket(ada, PDF.length);
    assertThat(send(t.url(), "application/pdf", new byte[PDF.length + 1])).isEqualTo(403);
    assertThat(send(t.url(), "text/html", PDF)).isEqualTo(403);
    assertThat(storage(HttpRequest.newBuilder(t.url())).statusCode()).as("reading").isEqualTo(403);
    URI elsewhere = URI.create(t.url().toString().replace(t.id().toString(), "other"));
    assertThat(send(elsewhere, "application/pdf", PDF)).isEqualTo(403);
    URI unsigned = URI.create(t.url().toString().split("\\?")[0]);
    assertThat(send(unsigned, "application/pdf", PDF)).isEqualTo(403);
    Answer early = call("POST", "/v1/uploads/" + t.id() + "/completion", ada, null);
    assertThat(early.status()).isEqualTo(409);
    assertThat(early.text("code")).isEqualTo("NOT_UPLOADED");
  }

  @Test
  void onlyTheUploaderSeesAnUpload() {
    Person ada = Person.reader();
    UUID file = uploaded(ada, PDF);
    for (Person other : List.of(Person.reader(), Person.staff(UUID.randomUUID(), "manager"))) {
      assertThat(call("GET", "/v1/uploads/" + file, other, null).status()).isEqualTo(404);
      assertThat(call("DELETE", "/v1/uploads/" + file, other, null).status()).isEqualTo(404);
      assertThat(call("POST", "/v1/uploads/" + file + "/completion", other, null).status())
          .isEqualTo(404);
    }
    assertThat(call("GET", "/v1/uploads/" + file, null, null).status()).isEqualTo(401);
  }

  @Test
  void wrongKindsAndSizesAreRefused() {
    Person ada = Person.reader();
    assertThat(call("POST", "/v1/uploads", ada, upload("text/html", 10)).text("code"))
        .isEqualTo("CONTENT_TYPE_NOT_ALLOWED");
    for (long size : new long[] {0, -1, 10L * 1024 * 1024 + 1, Long.MAX_VALUE}) {
      assertThat(call("POST", "/v1/uploads", ada, upload("application/pdf", size)).text("code"))
          .isEqualTo("SIZE_NOT_ALLOWED");
    }
    assertThat(
            call(
                    "POST",
                    "/v1/uploads",
                    ada,
                    "{\"purpose\": \"x\", \"content_type\": \"application/pdf\", \"size_bytes\": 1}")
                .text("code"))
        .isEqualTo("PURPOSE_INVALID");
    assertThat(call("POST", "/v1/uploads", ada, "{}").status()).isEqualTo(400);
  }

  @Test
  void fiftyADayEvenAtOnceAndEvenAfterDeleting() throws Exception {
    Person ada = Person.reader();
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(12)) {
      var all =
          IntStream.range(0, 60)
              .mapToObj(i ->
                  pool.submit(() ->
                      call("POST", "/v1/uploads", ada, upload("application/pdf", 5)).status()))
              .toList();
      int made = 0;
      for (var f : all) {
        made += f.get() == 201 ? 1 : 0;
      }
      assertThat(made).isEqualTo(50);
    }
    CLOCK.advance(Duration.ofHours(2));
    sweep.clear();
    sweep.clear();
    assertThat(call("POST", "/v1/uploads", ada, upload("application/pdf", 5)).status())
        .isEqualTo(429);
    CLOCK.advance(Duration.ofHours(23));
    assertThat(call("POST", "/v1/uploads", ada, upload("application/pdf", 5)).status())
        .isEqualTo(201);
  }

  @Test
  void completingManyTimesAtOnceScansOnce() throws Exception {
    Person ada = Person.reader();
    Ticket t = ticket(ada, PDF.length);
    send(t.url(), "application/pdf", PDF);
    try (var pool = java.util.concurrent.Executors.newFixedThreadPool(8)) {
      var all =
          IntStream.range(0, 8)
              .mapToObj(i ->
                  pool.submit(() ->
                      call("POST", "/v1/uploads/" + t.id() + "/completion", ada, null).status()))
              .toList();
      for (var f : all) {
        assertThat(f.get()).isEqualTo(200);
      }
    }
    ScanRequested job = job(t.id());
    assertThat(storage.size(Area.QUARANTINE, job.getObjectKey())).hasValue(PDF.length);
    assertThat(nextJob(t.id())).isNull();
  }

  @Test
  void aScanWithNoAnswerIsAskedForAgain() {
    Person ada = Person.reader();
    UUID file = uploaded(ada, PDF);
    ScanRequested first = job(file);
    sweep.askAgain();
    assertThat(peek(file)).as("not yet").isNull();
    CLOCK.advance(Duration.ofMinutes(11));
    sweep.askAgain();
    assertThat(job(file).getObjectKey()).isEqualTo(first.getObjectKey());
    sweep.askAgain();
    assertThat(peek(file)).as("put off").isNull();
  }

  private ScanRequested peek(UUID file) {
    try {
      return nextJob(file);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  @Test
  void anAnswerAboutSomethingElseChangesNothing() {
    Person ada = Person.reader();
    UUID file = uploaded(ada, PDF);
    ScanRequested job = job(file);
    answer(job.toBuilder().setObjectKey("incoming/" + file).build(), true, null);
    answer(job.toBuilder().setFileId(UUID.randomUUID().toString()).build(), true, null);
    rabbit.send("", ANSWER, new Message("junk".getBytes()));
    rabbit.send("", ANSWER, new Message(new byte[0]));
    await().atMost(Duration.ofSeconds(10)).until(() -> rabbit.receive(ANSWER + ".dlq") != null);
    assertThat(call("GET", "/v1/uploads/" + file, ada, null).text("status")).isEqualTo("checking");
    answer(job, false, "not a code; drop table"); // a reason nobody can use
    awaitStatus(ada, file, "blocked");
    assertThat(call("GET", "/v1/uploads/" + file, ada, null).text("reason_code"))
        .isEqualTo("CHECK_FAILED");
  }

  @Test
  void deletingAnUploadClearsStorageEvenWhenTheAnswerComesLate() {
    Person ada = Person.reader();
    Ticket t = ticket(ada, PDF.length);
    send(t.url(), "application/pdf", PDF);
    call("POST", "/v1/uploads/" + t.id() + "/completion", ada, null);
    ScanRequested job = job(t.id());
    assertThat(call("DELETE", "/v1/uploads/" + t.id(), ada, null).status()).isEqualTo(204);
    assertThat(call("GET", "/v1/uploads/" + t.id(), ada, null).status()).isEqualTo(404);
    answer(job, true, null);
    sweep.clear();
    send(t.url(), "application/pdf", PDF); // its link still works for a while
    CLOCK.advance(Duration.ofHours(2));
    sweep.clear();
    assertThat(storage.size(Area.QUARANTINE, job.getObjectKey())).isEmpty();
    assertThat(storage.size(Area.QUARANTINE, "incoming/" + t.id())).isEmpty();
    await()
        .atMost(Duration.ofSeconds(5))
        .untilAsserted(() -> assertThat(storage.size(Area.DOCUMENTS, t.id().toString())).isEmpty());
  }

  @Test
  void whatNobodyUsesGoes() {
    Person ada = Person.reader();
    UUID ready = uploaded(ada, PDF);
    answer(job(ready), true, null);
    awaitStatus(ada, ready, "ready");
    UUID waiting = ticket(ada, 5).id();
    CLOCK.advance(Duration.ofHours(2));
    sweep.clear();
    assertThat(call("GET", "/v1/uploads/" + waiting, ada, null).status()).isEqualTo(404);
    awaitStatus(ada, ready, "ready");
    CLOCK.advance(Duration.ofDays(30));
    sweep.clear();
    assertThat(storage.size(Area.DOCUMENTS, ready.toString())).isEmpty();
  }

  @Test
  void anErasedPersonsUploadsGo() {
    Person ada = Person.reader();
    Person bob = Person.reader();
    UUID hers = uploaded(ada, PDF);
    UUID his = uploaded(bob, PDF);
    publish(
        "users.account.deleted.v1",
        ada.account().toString(),
        AccountDeleted.newBuilder()
            .setEnvelope(envelope("users"))
            .setAccountId(ada.account().toString())
            .build()
            .toByteArray());
    await()
        .atMost(Duration.ofSeconds(20))
        .untilAsserted(() ->
            assertThat(call("GET", "/v1/uploads/" + hers, ada, null).status()).isEqualTo(404));
    assertThat(call("GET", "/v1/uploads/" + his, bob, null).status()).isEqualTo(200);
  }
}

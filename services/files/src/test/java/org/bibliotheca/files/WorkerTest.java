package org.bibliotheca.files;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import bibliotheca.files.v1.Jobs.ScanRecordRequested;
import bibliotheca.files.v1.Jobs.ScanRequested;
import java.time.Duration;
import java.util.UUID;
import org.bibliotheca.files.application.Storage;
import org.bibliotheca.files.application.Sweep;
import org.junit.jupiter.api.AfterEach;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Autowired;

/** The test stands in for the Rust worker: it takes the jobs and answers them. */
abstract class WorkerTest extends IntegrationTest {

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

  ScanRequested nextJob(UUID file) throws Exception {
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

  UUID ready(Person person) {
    UUID file = uploaded(person, PDF);
    answer(job(file), true, null);
    awaitStatus(person, file, "ready");
    return file;
  }

  ScanRequested peek(UUID file) {
    try {
      return nextJob(file);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }
}

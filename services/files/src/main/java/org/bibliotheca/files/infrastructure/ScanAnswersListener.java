package org.bibliotheca.files.infrastructure;

import bibliotheca.files.v1.Jobs.ScanRecordRequested;
import com.google.protobuf.InvalidProtocolBufferException;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bibliotheca.files.application.Checks;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;

/**
 * What the worker found. Anything that fails goes to the dead-letter queue (application.yaml).
 * Nothing is lost: the file has no answer yet, so the sweep asks for its scan again.
 */
@Component
class ScanAnswersListener {

  static final String JOB = "files.scan-record.requested.v1";
  static final String DEAD = JOB + ".dlq";

  private static final Logger log = LoggerFactory.getLogger(ScanAnswersListener.class);
  private static final Pattern SHA256 = Pattern.compile("[0-9a-f]{64}");

  private final Checks checks;

  ScanAnswersListener(Checks checks) {
    this.checks = checks;
  }

  @RabbitListener(queues = JOB)
  void onAnswer(Message message) {
    try {
      ScanRecordRequested answer = ScanRecordRequested.parseFrom(message.getBody());
      UUID file = UUID.fromString(answer.getFileId());
      if (answer.getObjectKey().isEmpty()) {
        throw new IllegalArgumentException("no object key");
      }
      if (!answer.getClean()) {
        checks.refused(file, answer.getObjectKey(), answer.getReasonCode());
        return;
      }
      if (!SHA256.matcher(answer.getSha256()).matches()) {
        throw new IllegalArgumentException("no hash");
      }
      checks.clean(file, answer.getObjectKey(), answer.getSha256());
    } catch (InvalidProtocolBufferException | IllegalArgumentException e) {
      log.error("A scan answer cannot be read: {}", e.getClass().getSimpleName());
      throw new org.springframework.amqp.AmqpRejectAndDontRequeueException("unreadable");
    }
  }
}

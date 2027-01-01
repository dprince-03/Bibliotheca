package org.bibliotheca.files.infrastructure;

import bibliotheca.files.v1.Jobs.ScanRequested;
import java.util.UUID;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.bibliotheca.files.application.ScanQueue;
import org.bibliotheca.files.application.StoredFile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** Jobs for the Rust worker (docs/EVENTS_AND_JOBS.md). */
@Component
class RabbitScanQueue implements ScanQueue {

  static final String JOB = "files.scan.requested.v1";
  private static final Logger log = LoggerFactory.getLogger(RabbitScanQueue.class);
  private static final long CONFIRM_SECONDS = 1;

  private final RabbitTemplate rabbit;
  private final Envelopes envelopes;

  RabbitScanQueue(RabbitTemplate rabbit, Envelopes envelopes) {
    this.rabbit = rabbit;
    this.envelopes = envelopes;
  }

  @Override
  public boolean send(StoredFile file) {
    ScanRequested job =
        ScanRequested.newBuilder()
            .setEnvelope(envelopes.next(file.tenantId()))
            .setFileId(file.id().toString())
            .setObjectKey(file.scanKey())
            .setContentType(file.contentType())
            .setSizeBytes(file.sizeBytes())
            .build();
    Message message =
        MessageBuilder.withBody(job.toByteArray())
            .setMessageId(job.getEnvelope().getEventId())
            .setType(JOB)
            .setContentType("application/x-protobuf")
            .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
            .build();
    CorrelationData confirm = new CorrelationData(UUID.randomUUID().toString());
    try {
      rabbit.send("", JOB, message, confirm); // the default exchange: the key is the queue's name
      if (confirm.getFuture().get(CONFIRM_SECONDS, TimeUnit.SECONDS).ack()) {
        return true;
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
    } catch (AmqpException | ExecutionException | TimeoutException e) {
      // said below
    }
    log.warn("The scan of file {} was not queued; it is tried again later", file.id());
    return false;
  }
}

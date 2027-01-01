package org.bibliotheca.email.infrastructure;

import bibliotheca.email.v1.Jobs.SendRequested;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.MeterRegistry;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.bibliotheca.email.application.Sending;
import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent.Reason;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;

/**
 * Takes jobs from the two queues. Each queue has its own workers, so a flood of bulk email never
 * holds up a password reset (NTF-03). A job leaves its queue only when it is sent, or safely in the
 * next queue.
 */
public class EmailWorker {

  /** Tries made so far, on a job that has been retried. */
  static final String ATTEMPTS = "x-attempts";

  /** Why a dead job died, for whoever looks (docs/runbooks/dead-letter-queue.md). */
  static final String REASON = "x-reason";

  private static final Logger log = LoggerFactory.getLogger(EmailWorker.class);
  private static final long CONFIRM_SECONDS = 5;

  private final Sending sending;
  private final RabbitTemplate rabbit;
  private final List<Duration> waits;
  private final MeterRegistry meters;

  public EmailWorker(
      Sending sending, RabbitTemplate rabbit, List<Duration> waits, MeterRegistry meters) {
    this.sending = sending;
    this.rabbit = rabbit;
    this.waits = waits;
    this.meters = meters;
  }

  @RabbitListener(queues = EmailQueues.URGENT, concurrency = "4")
  void urgent(Message message) {
    handle(EmailQueues.URGENT, message);
  }

  @RabbitListener(queues = EmailQueues.BULK, concurrency = "1")
  void bulk(Message message) {
    handle(EmailQueues.BULK, message);
  }

  private void handle(String queue, Message message) {
    Email email;
    try {
      email = read(message.getBody());
    } catch (InvalidProtocolBufferException | IllegalArgumentException e) {
      log.error("A job on {} cannot be read: {}", queue, e.getClass().getSimpleName());
      bury(queue, message, 0, Reason.JOB_INVALID);
      return;
    }
    int before = attempts(message);
    boolean last = before >= waits.size();
    Optional<Reason> problem = sending.attempt(email, last);
    if (problem.isEmpty()) {
      return;
    }
    Reason reason = problem.get();
    if (!last && reason.temporary()) {
      move(EmailQueues.retry(queue, waits.get(before)), message, before + 1, reason);
    } else if (reason.fixable()) {
      bury(queue, message, before + 1, reason);
    }
    // Else the address is no good: the history says so, and the job, with the address, is dropped.
  }

  private void bury(String queue, Message message, int attempts, Reason reason) {
    move(EmailQueues.dead(queue), message, attempts, reason);
    meters.counter("email.jobs.dead", "reason", reason.name()).increment();
  }

  /**
   * @throws IllegalStateException if RabbitMQ does not say it has the job; the job then stays where
   *     it was, and comes again
   */
  private void move(String to, Message message, int attempts, Reason reason) {
    MessageProperties properties = new MessageProperties();
    properties.setMessageId(message.getMessageProperties().getMessageId());
    properties.setType(EmailQueues.JOB);
    properties.setContentType("application/x-protobuf");
    properties.setDeliveryMode(MessageDeliveryMode.PERSISTENT);
    properties.setHeader(REASON, reason.name());
    if (!to.endsWith(EmailQueues.DEAD)) {
      properties.setHeader(ATTEMPTS, attempts); // a job moved back from the dead starts afresh
    }
    CorrelationData confirm = new CorrelationData(UUID.randomUUID().toString());
    boolean kept;
    try {
      rabbit.send("", to, new Message(message.getBody(), properties), confirm);
      kept =
          confirm.getFuture().get(CONFIRM_SECONDS, TimeUnit.SECONDS).ack()
              && confirm.getReturned() == null;
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      kept = false;
    } catch (Exception e) {
      kept = false;
    }
    if (!kept) {
      throw new IllegalStateException("RabbitMQ did not take a job for " + to);
    }
  }

  private static int attempts(Message message) {
    Object value = message.getMessageProperties().getHeader(ATTEMPTS);
    return value instanceof Number n ? Math.max(0, n.intValue()) : 0;
  }

  /**
   * @throws IllegalArgumentException if an ID is not a UUID or the address is missing
   */
  private static Email read(byte[] body) throws InvalidProtocolBufferException {
    SendRequested job = SendRequested.parseFrom(body);
    if (job.getTo().isBlank()) {
      throw new IllegalArgumentException("no address");
    }
    return new Email(
        UUID.fromString(job.getEnvelope().getEventId()),
        job.getAccountId().isEmpty() ? null : UUID.fromString(job.getAccountId()),
        job.getTo(),
        job.getTemplate(),
        job.getLanguage(),
        job.hasLink() ? job.getLink() : null,
        job.getValuesMap());
  }
}

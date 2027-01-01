package org.bibliotheca.notification.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.email.v1.Jobs.SendRequested;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import org.bibliotheca.notification.application.EmailQueue;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.springframework.amqp.AmqpException;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageDeliveryMode;
import org.springframework.amqp.rabbit.connection.CorrelationData;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

/** The email service's job queues, on RabbitMQ (docs/EVENTS_AND_JOBS.md). */
@Component
class RabbitEmailQueue implements EmailQueue {

  static final String JOB = "email.send.requested.v1";
  static final String URGENT = JOB + ".urgent";
  static final String BULK = JOB + ".bulk";
  private static final long CONFIRM_SECONDS = 5;

  private final RabbitTemplate rabbit;
  private final EventEnvelopes envelopes;

  RabbitEmailQueue(RabbitTemplate rabbit, EventEnvelopes envelopes) {
    this.rabbit = rabbit;
    this.envelopes = envelopes;
  }

  @Override
  public void send(Email email, Priority priority) {
    NewEnvelope e = envelopes.next();
    String id = email.id().toString();
    SendRequested.Builder job =
        SendRequested.newBuilder()
            .setEnvelope(
                Envelope.newBuilder()
                    .setEventId(id)
                    .setOccurredAt(e.occurredAt())
                    .setProducer(e.producer())
                    .setTraceparent(e.traceparent()))
            .setTo(email.to())
            .setTemplate(email.template())
            .setLanguage(email.language())
            .putAllValues(email.values());
    if (email.accountId() != null) {
      job.setAccountId(email.accountId().toString());
    }
    if (email.link() != null) {
      job.setLink(email.link());
    }
    Message message =
        MessageBuilder.withBody(job.build().toByteArray())
            .setMessageId(id)
            .setType(JOB)
            .setContentType("application/x-protobuf")
            .setDeliveryMode(MessageDeliveryMode.PERSISTENT)
            .build();
    CorrelationData confirm = new CorrelationData(id);
    try {
      // The default exchange: the routing key is the queue's name.
      rabbit.send("", priority == Priority.URGENT ? URGENT : BULK, message, confirm);
      if (!confirm.getFuture().get(CONFIRM_SECONDS, TimeUnit.SECONDS).ack()) {
        throw new QueueUnavailable(null);
      }
    } catch (InterruptedException ex) {
      Thread.currentThread().interrupt();
      throw new QueueUnavailable(ex);
    } catch (AmqpException | ExecutionException | TimeoutException ex) {
      throw new QueueUnavailable(ex);
    }
  }
}

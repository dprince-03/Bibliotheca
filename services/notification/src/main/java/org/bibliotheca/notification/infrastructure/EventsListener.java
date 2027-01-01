package org.bibliotheca.notification.infrastructure;

import bibliotheca.auth.v1.Events.SessionStarted;
import bibliotheca.library.v1.Events.ApplicationDecided;
import bibliotheca.users.v1.Events.AccountDeleted;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.notification.application.Notifications;
import org.bibliotheca.notification.application.Notifications.Decision;
import org.bibliotheca.platform.events.EventEnvelope;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/**
 * The events people are told about. Handling one twice changes nothing: the inbox keeps one item
 * per event ID, and erasing again finds nothing. So there is no processed-events collection.
 */
@Component
class EventsListener {

  private static final Logger log = LoggerFactory.getLogger(EventsListener.class);

  private final Notifications notifications;
  private final Counter rejected;

  EventsListener(Notifications notifications, MeterRegistry meters) {
    this.notifications = notifications;
    this.rejected =
        Counter.builder("notification.events.rejected")
            .description("Events notification could not read and skipped")
            .register(meters);
  }

  @KafkaListener(topics = "auth.session.started.v1")
  void onSessionStarted(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        bytes -> {
          UUID eventId = EventEnvelope.read(bytes).eventId();
          SessionStarted event = SessionStarted.parseFrom(bytes);
          UUID account = UUID.fromString(event.getAccountId());
          UUID session = UUID.fromString(event.getSessionId());
          return () -> notifications.signedIn(eventId, account, session);
        });
  }

  @KafkaListener(topics = "library.application.decided.v1")
  void onApplicationDecided(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        bytes -> {
          UUID eventId = EventEnvelope.read(bytes).eventId();
          ApplicationDecided event = ApplicationDecided.parseFrom(bytes);
          UUID account = UUID.fromString(event.getOwnerAccountId());
          UUID tenant = UUID.fromString(event.getTenantId());
          Decision decision =
              switch (event.getDecision()) {
                case "approved" -> Decision.APPROVED;
                case "rejected" -> Decision.REJECTED;
                case "needs_information" -> Decision.NEEDS_INFORMATION;
                default -> throw new IllegalArgumentException("not a decision");
              };
          return () -> notifications.applicationDecided(eventId, account, tenant, decision);
        });
  }

  @KafkaListener(topics = "users.account.deleted.v1")
  void onAccountDeleted(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        bytes -> {
          UUID account = UUID.fromString(AccountDeleted.parseFrom(bytes).getAccountId());
          return () -> notifications.erase(account);
        });
  }

  /** Reads an event and gives back the work it asks for. */
  private interface Reader {
    Runnable read(byte[] message) throws InvalidProtocolBufferException;
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. A failure in the work itself is thrown, so the event comes again
   * (KafkaConfig).
   */
  private void handle(ConsumerRecord<String, byte[]> message, Reader reader) {
    Runnable work;
    try {
      work = reader.read(message.value());
    } catch (IllegalArgumentException | InvalidProtocolBufferException e) {
      rejected.increment();
      // Where it is; never its content.
      log.warn(
          "Skipped an event at {}-{}@{}: {}",
          message.topic(),
          message.partition(),
          message.offset(),
          e.getClass().getSimpleName());
      return;
    }
    work.run();
  }
}

package org.bibliotheca.library.infrastructure;

import bibliotheca.users.v1.Events.AccountDeleted;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.library.application.Applications;
import org.bibliotheca.platform.events.EventEnvelope;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Erased accounts from users, each handled once per event. */
@Component
class UsersEventsListener {

  static final String DELETED = "users.account.deleted.v1";
  private static final Logger log = LoggerFactory.getLogger(UsersEventsListener.class);

  private final ProcessedEvents processed;
  private final Applications applications;
  private final Counter rejected;

  UsersEventsListener(ProcessedEvents processed, Applications applications, MeterRegistry meters) {
    this.processed = processed;
    this.applications = applications;
    this.rejected =
        Counter.builder("library.events.rejected")
            .description("Events library could not read and skipped")
            .register(meters);
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. Any other failure is thrown so the event comes again (KafkaConfig).
   */
  @KafkaListener(topics = DELETED)
  void onDeleted(ConsumerRecord<String, byte[]> message) {
    UUID accountId;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      accountId = UUID.fromString(AccountDeleted.parseFrom(message.value()).getAccountId());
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
    processed.handleOnce(
        "library.on-account-deleted",
        message.value(),
        () -> applications.accountDeleted(accountId));
  }
}

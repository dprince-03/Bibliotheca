package org.bibliotheca.auth.infrastructure;

import bibliotheca.users.v1.Events.AccountDeleted;
import bibliotheca.users.v1.Events.AccountSuspended;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.auth.application.AccountLifecycle;
import org.bibliotheca.platform.events.EventEnvelope;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Account status changes from users (ACC-12), each handled once per event. */
@Component
class UsersEventsListener {

  static final String SUSPENDED = "users.account.suspended.v1";
  static final String DELETED = "users.account.deleted.v1";
  private static final Logger log = LoggerFactory.getLogger(UsersEventsListener.class);

  private final ProcessedEvents processed;
  private final AccountLifecycle lifecycle;
  private final Counter rejected;

  UsersEventsListener(ProcessedEvents processed, AccountLifecycle lifecycle, MeterRegistry meters) {
    this.processed = processed;
    this.lifecycle = lifecycle;
    this.rejected =
        Counter.builder("auth.events.rejected")
            .description("Events auth could not read and skipped")
            .register(meters);
  }

  @KafkaListener(topics = SUSPENDED)
  void onSuspended(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "auth.on-account-suspended",
        () -> {
          try {
            return UUID.fromString(AccountSuspended.parseFrom(message.value()).getAccountId());
          } catch (InvalidProtocolBufferException e) {
            throw new IllegalArgumentException("not an AccountSuspended message");
          }
        },
        lifecycle::suspended);
  }

  @KafkaListener(topics = DELETED)
  void onDeleted(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "auth.on-account-deleted",
        () -> {
          try {
            return UUID.fromString(AccountDeleted.parseFrom(message.value()).getAccountId());
          } catch (InvalidProtocolBufferException e) {
            throw new IllegalArgumentException("not an AccountDeleted message");
          }
        },
        lifecycle::deleted);
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. Any other failure, such as the database being down, is thrown so the
   * event comes again (KafkaConfig).
   */
  private void handle(
      ConsumerRecord<String, byte[]> message,
      String consumer,
      Supplier<UUID> account,
      Consumer<UUID> action) {
    UUID accountId;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      accountId = account.get();
    } catch (IllegalArgumentException e) {
      rejected.increment();
      // Where it is; never its content.
      log.warn(
          "Skipped an event at {}-{}@{}: {}",
          message.topic(),
          message.partition(),
          message.offset(),
          e.getMessage());
      return;
    }
    processed.handleOnce(consumer, message.value(), () -> action.accept(accountId));
  }
}

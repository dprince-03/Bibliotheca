package org.bibliotheca.users.infrastructure;

import bibliotheca.auth.v1.Events.AccountRegistered;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.platform.events.EventEnvelope;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.bibliotheca.users.application.Registrations;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** New accounts from auth, each handled once per event. */
@Component
class AuthEventsListener {

  static final String REGISTERED = "auth.account.registered.v1";
  private static final Logger log = LoggerFactory.getLogger(AuthEventsListener.class);

  private final ProcessedEvents processed;
  private final Registrations registrations;
  private final Counter rejected;

  AuthEventsListener(ProcessedEvents processed, Registrations registrations, MeterRegistry meters) {
    this.processed = processed;
    this.registrations = registrations;
    this.rejected =
        Counter.builder("users.events.rejected")
            .description("Events users could not read and skipped")
            .register(meters);
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. Any other failure is thrown so the event comes again (KafkaConfig).
   */
  @KafkaListener(topics = REGISTERED)
  void onRegistered(ConsumerRecord<String, byte[]> message) {
    UUID accountId;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      accountId = UUID.fromString(AccountRegistered.parseFrom(message.value()).getAccountId());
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
        "users.on-account-registered", message.value(), () -> registrations.registered(accountId));
  }
}

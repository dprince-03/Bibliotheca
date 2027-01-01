package org.bibliotheca.email.infrastructure;

import bibliotheca.users.v1.Events.AccountDeleted;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.email.application.History;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Erases a deleted person's delivery history. Doing it twice finds nothing the second time. */
@Component
class AccountDeletedListener {

  private static final Logger log = LoggerFactory.getLogger(AccountDeletedListener.class);

  private final History history;
  private final Counter rejected;

  AccountDeletedListener(History history, MeterRegistry meters) {
    this.history = history;
    this.rejected =
        Counter.builder("email.events.rejected")
            .description("Events email could not read and skipped")
            .register(meters);
  }

  @KafkaListener(topics = "users.account.deleted.v1")
  void onAccountDeleted(ConsumerRecord<String, byte[]> message) {
    UUID account;
    try {
      account = UUID.fromString(AccountDeleted.parseFrom(message.value()).getAccountId());
    } catch (IllegalArgumentException | InvalidProtocolBufferException e) {
      // A producer's bug: trying again cannot fix it. Where it is; never its content.
      rejected.increment();
      log.warn(
          "Skipped an event at {}-{}@{}: {}",
          message.topic(),
          message.partition(),
          message.offset(),
          e.getClass().getSimpleName());
      return;
    }
    history.erase(account);
  }
}

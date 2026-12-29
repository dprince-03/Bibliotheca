package org.bibliotheca.auth.infrastructure;

import bibliotheca.users.v1.Events.AccountDeleted;
import bibliotheca.users.v1.Events.AccountSuspended;
import bibliotheca.users.v1.Events.RoleGranted;
import bibliotheca.users.v1.Events.RoleRevoked;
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

/** Account status (ACC-12) and role changes (ACC-10) from users, each handled once per event. */
@Component
class UsersEventsListener {

  static final String SUSPENDED = "users.account.suspended.v1";
  static final String DELETED = "users.account.deleted.v1";
  static final String ROLE_GRANTED = "users.role.granted.v1";
  static final String ROLE_REVOKED = "users.role.revoked.v1";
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

  /** One role in one tenant, as both role events carry it. */
  private record Grant(UUID accountId, UUID tenantId, String role) {

    static Grant of(String accountId, String tenantId, String role) {
      if (role.isBlank() || !role.matches("[a-z][a-z0-9_.]{0,62}")) {
        throw new IllegalArgumentException("not a role code");
      }
      return new Grant(UUID.fromString(accountId), UUID.fromString(tenantId), role);
    }
  }

  @KafkaListener(topics = ROLE_GRANTED)
  void onRoleGranted(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "auth.on-role-granted",
        () -> {
          try {
            RoleGranted e = RoleGranted.parseFrom(message.value());
            return Grant.of(e.getAccountId(), e.getTenantId(), e.getRole());
          } catch (InvalidProtocolBufferException e) {
            throw new IllegalArgumentException("not a RoleGranted message");
          }
        },
        g -> lifecycle.roleGranted(g.accountId(), g.tenantId(), g.role()));
  }

  @KafkaListener(topics = ROLE_REVOKED)
  void onRoleRevoked(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "auth.on-role-revoked",
        () -> {
          try {
            RoleRevoked e = RoleRevoked.parseFrom(message.value());
            return Grant.of(e.getAccountId(), e.getTenantId(), e.getRole());
          } catch (InvalidProtocolBufferException e) {
            throw new IllegalArgumentException("not a RoleRevoked message");
          }
        },
        g -> lifecycle.roleRevoked(g.accountId(), g.tenantId(), g.role()));
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. Any other failure, such as the database being down, is thrown so the
   * event comes again (KafkaConfig).
   */
  private <T> void handle(
      ConsumerRecord<String, byte[]> message,
      String consumer,
      Supplier<T> read,
      Consumer<T> action) {
    T payload;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      payload = read.get();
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
    processed.handleOnce(consumer, message.value(), () -> action.accept(payload));
  }
}

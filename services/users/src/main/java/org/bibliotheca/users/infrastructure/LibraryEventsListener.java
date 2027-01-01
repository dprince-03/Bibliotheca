package org.bibliotheca.users.infrastructure;

import bibliotheca.library.v1.Events.ApplicationDecided;
import bibliotheca.library.v1.Events.StaffInvitationAccepted;
import com.google.protobuf.InvalidProtocolBufferException;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.UUID;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.bibliotheca.platform.events.EventEnvelope;
import org.bibliotheca.platform.events.ProcessedEvents;
import org.bibliotheca.users.application.StaffRoles;
import org.bibliotheca.users.domain.Roles;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

/** Roles that follow from what library decided, each event handled once. */
@Component
class LibraryEventsListener {

  private static final Logger log = LoggerFactory.getLogger(LibraryEventsListener.class);

  private final ProcessedEvents processed;
  private final StaffRoles roles;
  private final Counter rejected;

  LibraryEventsListener(ProcessedEvents processed, StaffRoles roles, MeterRegistry meters) {
    this.processed = processed;
    this.roles = roles;
    this.rejected =
        Counter.builder("users.events.rejected")
            .description("Events users could not read and skipped")
            .register(meters);
  }

  private interface Reading {
    /** What to do, or null for nothing. */
    Runnable read() throws InvalidProtocolBufferException;
  }

  @KafkaListener(topics = "library.application.decided.v1")
  void onDecided(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "users.on-application-decided",
        () -> {
          ApplicationDecided e = ApplicationDecided.parseFrom(message.value());
          if (!e.getDecision().equals("approved")) {
            return null;
          }
          UUID tenant = tenant(e.getTenantId(), message);
          UUID owner = UUID.fromString(e.getOwnerAccountId());
          Roles.ownerOf(e.getTenantType());
          return () -> roles.approved(tenant, e.getTenantType(), owner);
        });
  }

  @KafkaListener(topics = "library.staff-invitation.accepted.v1")
  void onInvitationAccepted(ConsumerRecord<String, byte[]> message) {
    handle(
        message,
        "users.on-staff-invitation-accepted",
        () -> {
          StaffInvitationAccepted e = StaffInvitationAccepted.parseFrom(message.value());
          UUID tenant = tenant(e.getTenantId(), message);
          UUID account = UUID.fromString(e.getAccountId());
          if (!Roles.invited(e.getRole())) {
            throw new IllegalArgumentException("not a role people are invited to");
          }
          return () -> roles.invitationAccepted(tenant, account, e.getRole());
        });
  }

  /** The handler runs as the envelope's tenant, so both have to name the same one. */
  private static UUID tenant(String id, ConsumerRecord<String, byte[]> message) {
    UUID tenant = UUID.fromString(id);
    if (!tenant.equals(EventEnvelope.read(message.value()).tenantId().orElse(null))
        || tenant.equals(Roles.PLATFORM)) {
      throw new IllegalArgumentException("not the envelope's tenant");
    }
    return tenant;
  }

  /**
   * An event that cannot be read is a producer's bug: retrying cannot fix it, so it is counted for
   * an alert and skipped. Any other failure is thrown so the event comes again (KafkaConfig).
   */
  private void handle(ConsumerRecord<String, byte[]> message, String consumer, Reading reading) {
    Runnable action;
    try {
      EventEnvelope.read(message.value()); // checked here, so handleOnce cannot refuse it
      action = reading.read();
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
    if (action != null) {
      processed.handleOnce(consumer, message.value(), action);
    }
  }
}

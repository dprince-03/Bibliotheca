package org.bibliotheca.audit.infrastructure;

import bibliotheca.audit.v1.Events.ActionRecorded;
import com.google.protobuf.InvalidProtocolBufferException;
import java.time.OffsetDateTime;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bibliotheca.audit.domain.ActorType;
import org.bibliotheca.audit.domain.AuditRecord;
import org.bibliotheca.audit.domain.InvalidAuditRecord;
import org.bibliotheca.platform.events.EventEnvelope;

/** Turns an audit.action.recorded.v1 message into a record. */
final class ActionRecordedMessages {

  /** W3C trace context: version, trace ID, parent ID, flags. */
  private static final Pattern TRACEPARENT =
      Pattern.compile("[0-9a-f]{2}-([0-9a-f]{32})-[0-9a-f]{16}-[0-9a-f]{2}");

  private ActionRecordedMessages() {}

  /**
   * @throws InvalidAuditRecord if the message cannot be read or misses a field
   */
  static AuditRecord read(byte[] message) {
    EventEnvelope envelope;
    ActionRecorded event;
    try {
      envelope = EventEnvelope.read(message);
      event = ActionRecorded.parseFrom(message);
    } catch (IllegalArgumentException | InvalidProtocolBufferException e) {
      throw new InvalidAuditRecord("the message is not an ActionRecorded with an envelope");
    }
    return new AuditRecord(
        envelope.eventId(),
        occurredAt(envelope.occurredAt()),
        envelope.producer(),
        event.getAction(),
        actorType(event),
        actorAccountId(event),
        envelope.tenantId().orElse(null),
        event.hasTarget() ? emptyToNull(event.getTarget().getType()) : null,
        event.hasTarget() ? emptyToNull(event.getTarget().getId()) : null,
        emptyToNull(event.getReasonCode()),
        traceId(envelope.traceparent()),
        null);
  }

  private static java.time.Instant occurredAt(String text) {
    try {
      // PostgreSQL keeps microseconds; cut here so a record reads back exactly as kept.
      return OffsetDateTime.parse(text).toInstant().truncatedTo(ChronoUnit.MICROS);
    } catch (RuntimeException e) {
      throw new InvalidAuditRecord("the event time is not an RFC 3339 time");
    }
  }

  private static ActorType actorType(ActionRecorded event) {
    return switch (event.getActor().getType()) {
      case ACTOR_TYPE_ACCOUNT -> ActorType.ACCOUNT;
      case ACTOR_TYPE_SERVICE -> ActorType.SERVICE;
      default -> null; // AuditRules refuses it
    };
  }

  private static UUID actorAccountId(ActionRecorded event) {
    String id = event.getActor().getAccountId();
    if (id.isEmpty()) {
      return null;
    }
    try {
      return UUID.fromString(id);
    } catch (IllegalArgumentException e) {
      throw new InvalidAuditRecord("the actor's account ID is not a UUID");
    }
  }

  /** The trace ID, or null when there is no valid trace context. */
  private static String traceId(String traceparent) {
    Matcher m = TRACEPARENT.matcher(traceparent == null ? "" : traceparent);
    if (!m.matches() || m.group(1).chars().allMatch(c -> c == '0')) {
      return null;
    }
    return m.group(1);
  }

  private static String emptyToNull(String s) {
    return s.isEmpty() ? null : s;
  }
}

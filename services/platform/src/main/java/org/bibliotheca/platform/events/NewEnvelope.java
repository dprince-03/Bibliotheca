package org.bibliotheca.platform.events;

import java.util.Optional;

/**
 * The values for a new message's {@code bibliotheca.common.v1.Envelope}. The service copies them
 * into its generated Protobuf builder.
 */
public final class NewEnvelope {

  private final String eventId;
  private final String occurredAt;
  private final String producer;
  private final String tenantId;
  private final String traceparent;

  NewEnvelope(
      String eventId, String occurredAt, String producer, String tenantId, String traceparent) {
    this.eventId = eventId;
    this.occurredAt = occurredAt;
    this.producer = producer;
    this.tenantId = tenantId;
    this.traceparent = traceparent;
  }

  /** A UUIDv7. */
  public String eventId() {
    return eventId;
  }

  /** RFC 3339 in UTC. */
  public String occurredAt() {
    return occurredAt;
  }

  /** The service name. */
  public String producer() {
    return producer;
  }

  /** Set only for tenant-owned events. */
  public Optional<String> tenantId() {
    return Optional.ofNullable(tenantId);
  }

  /** The current span, or empty when nothing is traced. */
  public String traceparent() {
    return traceparent;
  }
}

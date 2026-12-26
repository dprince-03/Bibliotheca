package org.bibliotheca.platform.events;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.tracing.TraceIds;

/** Makes the envelope for each new event or job this service sends. */
public final class EventEnvelopes {

  private final String producer;
  private final Clock clock;

  public EventEnvelopes(String producer, Clock clock) {
    if (producer == null || producer.isBlank()) {
      throw new IllegalArgumentException("producer must be the service name");
    }
    this.producer = producer;
    this.clock = clock;
  }

  /** For an event that belongs to no tenant, such as one about a reader's account. */
  public NewEnvelope next() {
    return next(null);
  }

  public NewEnvelope next(UUID tenantIdOrNull) {
    Instant now = clock.instant().truncatedTo(ChronoUnit.MILLIS);
    return new NewEnvelope(
        Ids.newId(now.toEpochMilli()).toString(),
        now.toString(),
        producer,
        tenantIdOrNull == null ? null : tenantIdOrNull.toString(),
        TraceIds.currentTraceparent().orElse(""));
  }
}

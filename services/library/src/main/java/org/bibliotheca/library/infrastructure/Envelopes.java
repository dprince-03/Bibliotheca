package org.bibliotheca.library.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import java.util.UUID;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.springframework.stereotype.Component;

/** The platform library's envelope as the contract's message. */
@Component
class Envelopes {

  private final EventEnvelopes envelopes;

  Envelopes(EventEnvelopes envelopes) {
    this.envelopes = envelopes;
  }

  Envelope next(UUID tenantId) {
    NewEnvelope e = envelopes.next(tenantId);
    return Envelope.newBuilder()
        .setEventId(e.eventId())
        .setOccurredAt(e.occurredAt())
        .setProducer(e.producer())
        .setTenantId(tenantId.toString())
        .setTraceparent(e.traceparent())
        .build();
  }
}

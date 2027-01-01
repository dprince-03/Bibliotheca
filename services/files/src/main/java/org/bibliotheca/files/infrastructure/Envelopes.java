package org.bibliotheca.files.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import java.util.UUID;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.springframework.stereotype.Component;

@Component
class Envelopes {

  private final EventEnvelopes envelopes;

  Envelopes(EventEnvelopes envelopes) {
    this.envelopes = envelopes;
  }

  Envelope next(UUID tenantIdOrNull) {
    NewEnvelope e = envelopes.next(tenantIdOrNull);
    Envelope.Builder envelope =
        Envelope.newBuilder()
            .setEventId(e.eventId())
            .setOccurredAt(e.occurredAt())
            .setProducer(e.producer())
            .setTraceparent(e.traceparent());
    if (tenantIdOrNull != null) {
      envelope.setTenantId(tenantIdOrNull.toString());
    }
    return envelope.build();
  }
}

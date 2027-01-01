package org.bibliotheca.email.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.email.v1.Events.DeliveryFailed;
import org.bibliotheca.email.application.DeliveryEvents;
import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent.Reason;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

@Component
class OutboxDeliveryEvents implements DeliveryEvents {

  static final String FAILED = "email.delivery.failed.v1";

  private final Outbox outbox;
  private final EventEnvelopes envelopes;

  OutboxDeliveryEvents(Outbox outbox, EventEnvelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void failed(Email email, Reason reason) {
    NewEnvelope e = envelopes.next();
    DeliveryFailed.Builder event =
        DeliveryFailed.newBuilder()
            .setEnvelope(
                Envelope.newBuilder()
                    .setEventId(e.eventId())
                    .setOccurredAt(e.occurredAt())
                    .setProducer(e.producer())
                    .setTraceparent(e.traceparent()))
            .setDeliveryId(email.id().toString())
            .setTemplate(email.template())
            .setReasonCode(reason.name());
    if (email.accountId() != null) {
      event.setAccountId(email.accountId().toString());
    }
    outbox.add(FAILED, email.id().toString(), event.build().toByteArray());
  }
}

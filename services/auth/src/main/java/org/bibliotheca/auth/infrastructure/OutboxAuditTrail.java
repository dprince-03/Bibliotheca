package org.bibliotheca.auth.infrastructure;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.audit.v1.Events.Actor;
import bibliotheca.audit.v1.Events.ActorType;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import java.util.UUID;
import org.bibliotheca.auth.application.AuditTrail;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/** auth's sensitive actions, for audit (decided 2026-12-26: one shared event). */
@Component
class OutboxAuditTrail implements AuditTrail {

  static final String TOPIC = "audit.action.recorded.v1";

  private final Outbox outbox;
  private final EventEnvelopes envelopes;

  OutboxAuditTrail(Outbox outbox, EventEnvelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void recorded(String action, UUID actor) {
    recorded(action, actor, null);
  }

  @Override
  public void recorded(String action, UUID actor, UUID tenantId) {
    NewEnvelope e = envelopes.next(tenantId);
    Envelope.Builder envelope =
        Envelope.newBuilder()
            .setEventId(e.eventId())
            .setOccurredAt(e.occurredAt())
            .setProducer(e.producer())
            .setTraceparent(e.traceparent());
    e.tenantId().ifPresent(envelope::setTenantId);
    ActionRecorded event =
        ActionRecorded.newBuilder()
            .setEnvelope(envelope)
            .setAction(action)
            .setActor(
                Actor.newBuilder()
                    .setType(ActorType.ACTOR_TYPE_ACCOUNT)
                    .setAccountId(actor.toString()))
            .build();
    outbox.add(TOPIC, actor.toString(), event.toByteArray());
  }
}

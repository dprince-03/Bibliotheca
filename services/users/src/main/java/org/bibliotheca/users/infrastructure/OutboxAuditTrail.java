package org.bibliotheca.users.infrastructure;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.audit.v1.Events.Actor;
import bibliotheca.audit.v1.Events.ActorType;
import bibliotheca.audit.v1.Events.Target;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import java.util.UUID;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.bibliotheca.users.application.AuditTrail;
import org.springframework.stereotype.Component;

/** users' sensitive actions, for audit (decided 2026-12-26: one shared event). */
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
  public void byPerson(String action, UUID accountId) {
    send(
        action,
        Actor.newBuilder()
            .setType(ActorType.ACTOR_TYPE_ACCOUNT)
            .setAccountId(accountId.toString())
            .build(),
        accountId);
  }

  @Override
  public void byService(String action, UUID accountId) {
    send(action, Actor.newBuilder().setType(ActorType.ACTOR_TYPE_SERVICE).build(), accountId);
  }

  private void send(String action, Actor actor, UUID accountId) {
    NewEnvelope e = envelopes.next();
    ActionRecorded event =
        ActionRecorded.newBuilder()
            .setEnvelope(
                Envelope.newBuilder()
                    .setEventId(e.eventId())
                    .setOccurredAt(e.occurredAt())
                    .setProducer(e.producer())
                    .setTraceparent(e.traceparent()))
            .setAction(action)
            .setActor(actor)
            .setTarget(Target.newBuilder().setType("account").setId(accountId.toString()))
            .build();
    outbox.add(TOPIC, accountId.toString(), event.toByteArray());
  }
}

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

  @Override
  public void role(String action, UUID by, UUID tenantId, UUID grantId) {
    Actor.Builder actor = Actor.newBuilder();
    if (by == null) {
      actor.setType(ActorType.ACTOR_TYPE_SERVICE);
    } else {
      actor.setType(ActorType.ACTOR_TYPE_ACCOUNT).setAccountId(by.toString());
    }
    send(action, actor.build(), "role_grant", grantId, tenantId);
  }

  private void send(String action, Actor actor, UUID accountId) {
    send(action, actor, "account", accountId, null);
  }

  private void send(String action, Actor actor, String type, UUID target, UUID tenantIdOrNull) {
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
    ActionRecorded event =
        ActionRecorded.newBuilder()
            .setEnvelope(envelope)
            .setAction(action)
            .setActor(actor)
            .setTarget(Target.newBuilder().setType(type).setId(target.toString()))
            .build();
    UUID key = tenantIdOrNull == null ? target : tenantIdOrNull;
    outbox.add(TOPIC, key.toString(), event.toByteArray());
  }
}

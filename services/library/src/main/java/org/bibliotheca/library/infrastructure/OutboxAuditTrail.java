package org.bibliotheca.library.infrastructure;

import bibliotheca.audit.v1.Events.ActionRecorded;
import bibliotheca.audit.v1.Events.Actor;
import bibliotheca.audit.v1.Events.ActorType;
import bibliotheca.audit.v1.Events.Target;
import java.util.UUID;
import org.bibliotheca.library.application.AuditTrail;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/** library's sensitive actions, for audit (decided 2026-12-26: one shared event). */
@Component
class OutboxAuditTrail implements AuditTrail {

  static final String TOPIC = "audit.action.recorded.v1";

  private final Outbox outbox;
  private final Envelopes envelopes;

  OutboxAuditTrail(Outbox outbox, Envelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void byPerson(
      String action,
      UUID accountId,
      UUID tenantId,
      String targetType,
      UUID targetId,
      String reasonCode) {
    ActionRecorded.Builder event =
        ActionRecorded.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setAction(action)
            .setActor(
                Actor.newBuilder()
                    .setType(ActorType.ACTOR_TYPE_ACCOUNT)
                    .setAccountId(accountId.toString()))
            .setTarget(Target.newBuilder().setType(targetType).setId(targetId.toString()));
    if (reasonCode != null) {
      event.setReasonCode(reasonCode);
    }
    outbox.add(TOPIC, tenantId.toString(), event.build().toByteArray());
  }
}

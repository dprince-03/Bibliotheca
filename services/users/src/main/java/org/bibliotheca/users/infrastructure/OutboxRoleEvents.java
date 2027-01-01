package org.bibliotheca.users.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.users.v1.Events.RoleGranted;
import bibliotheca.users.v1.Events.RoleRevoked;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.bibliotheca.users.application.RoleEvents;
import org.bibliotheca.users.application.RoleGrants.Grant;
import org.springframework.stereotype.Component;

@Component
class OutboxRoleEvents implements RoleEvents {

  private final Outbox outbox;
  private final EventEnvelopes envelopes;

  OutboxRoleEvents(Outbox outbox, EventEnvelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void granted(Grant g) {
    outbox.add(
        "users.role.granted.v1",
        g.accountId().toString(),
        RoleGranted.newBuilder()
            .setEnvelope(envelope(g))
            .setAccountId(g.accountId().toString())
            .setTenantId(g.tenantId().toString())
            .setRole(g.role())
            .setGrantId(g.id().toString())
            .build()
            .toByteArray());
  }

  @Override
  public void revoked(Grant g) {
    outbox.add(
        "users.role.revoked.v1",
        g.accountId().toString(),
        RoleRevoked.newBuilder()
            .setEnvelope(envelope(g))
            .setAccountId(g.accountId().toString())
            .setTenantId(g.tenantId().toString())
            .setRole(g.role())
            .setGrantId(g.id().toString())
            .build()
            .toByteArray());
  }

  private Envelope envelope(Grant g) {
    NewEnvelope e = envelopes.next(g.tenantId());
    return Envelope.newBuilder()
        .setEventId(e.eventId())
        .setOccurredAt(e.occurredAt())
        .setProducer(e.producer())
        .setTraceparent(e.traceparent())
        .setTenantId(g.tenantId().toString())
        .build();
  }
}

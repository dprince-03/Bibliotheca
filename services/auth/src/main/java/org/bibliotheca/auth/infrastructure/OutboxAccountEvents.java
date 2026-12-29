package org.bibliotheca.auth.infrastructure;

import bibliotheca.auth.v1.Events.AccountRegistered;
import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import java.util.UUID;
import org.bibliotheca.auth.application.AccountEvents;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/** auth's events, written to the outbox in the caller's transaction. Accounts have no tenant. */
@Component
class OutboxAccountEvents implements AccountEvents {

  static final String REGISTERED = "auth.account.registered.v1";

  private final Outbox outbox;
  private final EventEnvelopes envelopes;

  OutboxAccountEvents(Outbox outbox, EventEnvelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void registered(UUID accountId) {
    AccountRegistered event =
        AccountRegistered.newBuilder()
            .setEnvelope(envelope())
            .setAccountId(accountId.toString())
            .build();
    outbox.add(REGISTERED, accountId.toString(), event.toByteArray());
  }

  private Envelope envelope() {
    NewEnvelope e = envelopes.next();
    return Envelope.newBuilder()
        .setEventId(e.eventId())
        .setOccurredAt(e.occurredAt())
        .setProducer(e.producer())
        .setTraceparent(e.traceparent())
        .build();
  }
}

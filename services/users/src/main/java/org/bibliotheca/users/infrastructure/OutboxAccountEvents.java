package org.bibliotheca.users.infrastructure;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import bibliotheca.users.v1.Events.AccountDeleted;
import java.util.UUID;
import org.bibliotheca.platform.events.EventEnvelopes;
import org.bibliotheca.platform.events.NewEnvelope;
import org.bibliotheca.platform.outbox.Outbox;
import org.bibliotheca.users.application.AccountEvents;
import org.springframework.stereotype.Component;

@Component
class OutboxAccountEvents implements AccountEvents {

  static final String DELETED = "users.account.deleted.v1";

  private final Outbox outbox;
  private final EventEnvelopes envelopes;

  OutboxAccountEvents(Outbox outbox, EventEnvelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void deleted(UUID accountId) {
    NewEnvelope e = envelopes.next();
    AccountDeleted event =
        AccountDeleted.newBuilder()
            .setEnvelope(
                Envelope.newBuilder()
                    .setEventId(e.eventId())
                    .setOccurredAt(e.occurredAt())
                    .setProducer(e.producer())
                    .setTraceparent(e.traceparent()))
            .setAccountId(accountId.toString())
            .build();
    // Keyed by account, so every event about one account stays in order.
    outbox.add(DELETED, accountId.toString(), event.toByteArray());
  }
}

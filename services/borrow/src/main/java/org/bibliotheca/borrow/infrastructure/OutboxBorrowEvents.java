package org.bibliotheca.borrow.infrastructure;

import bibliotheca.borrow.v1.Events.CopyAvailabilityChanged;
import java.util.UUID;
import org.bibliotheca.borrow.application.BorrowEvents;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/** Keyed by book, so the counts of one book arrive in order. */
@Component
class OutboxBorrowEvents implements BorrowEvents {

  static final String AVAILABILITY = "borrow.copy.availability-changed.v1";

  private final Outbox outbox;
  private final Envelopes envelopes;

  OutboxBorrowEvents(Outbox outbox, Envelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void availabilityChanged(UUID tenantId, UUID bookId, UUID branchId, int available) {
    CopyAvailabilityChanged event =
        CopyAvailabilityChanged.newBuilder()
            .setEnvelope(envelopes.next(tenantId))
            .setBookId(bookId.toString())
            .setTenantId(tenantId.toString())
            .setBranchId(branchId.toString())
            .setAvailable(available)
            .build();
    outbox.add(AVAILABILITY, bookId.toString(), event.toByteArray());
  }
}

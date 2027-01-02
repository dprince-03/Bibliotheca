package org.bibliotheca.borrow.application;

import java.util.UUID;

/** What borrow tells other services. Call inside the change's transaction. */
public interface BorrowEvents {

  void availabilityChanged(UUID tenantId, UUID bookId, UUID branchId, int available);
}

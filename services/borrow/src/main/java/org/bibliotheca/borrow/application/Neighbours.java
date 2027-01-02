package org.bibliotheca.borrow.application;

import java.util.UUID;

/** What borrow asks the services that own books and branches. Call outside a transaction. */
public interface Neighbours {

  /** Their answer about the organisation's own things. */
  enum Found {
    YES,
    /** It is there, and has no printed format. */
    NOT_PRINTED,
    NO,
    NO_ANSWER
  }

  Found printedBook(UUID tenantId, UUID bookId);

  Found branch(UUID tenantId, UUID branchId);
}

package org.bibliotheca.borrow.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.borrow.domain.Barcode;
import org.bibliotheca.borrow.domain.CopyStatus;

/** The copies an organisation has; removed ones are never given. */
public interface CopyStore {

  record Copy(
      UUID id, UUID bookId, UUID branchId, Barcode barcode, CopyStatus status, int version) {}

  /** What a list asks for; null means any. */
  record Filter(UUID bookId, UUID branchId, CopyStatus status, Barcode barcode) {}

  /** Newest first. */
  List<Copy> list(UUID tenantId, Filter filter, UUID beforeOrNull, int limit);

  Optional<Copy> find(UUID tenantId, UUID id);

  /**
   * Makes this transaction the only one changing how many copies of a book are available, until it
   * ends. Then the counts it publishes are right, and in order.
   */
  void lockBook(UUID tenantId, UUID bookId);

  void create(UUID tenantId, UUID id, UUID bookId, UUID branchId, Barcode barcode);

  /** False when that version is not the current one. */
  boolean replace(
      UUID tenantId, UUID id, int version, UUID branchId, Barcode barcode, CopyStatus status);

  void remove(UUID tenantId, UUID id);

  int available(UUID tenantId, UUID bookId, UUID branchId);
}

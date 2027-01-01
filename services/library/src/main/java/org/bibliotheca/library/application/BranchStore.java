package org.bibliotheca.library.application;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.domain.BranchDetails;

/** The open branches of one organisation. */
public interface BranchStore {

  record Versioned(SavedBranch branch, int version) {}

  /** Makes this transaction the only one opening or closing branches for the tenant. */
  void lock(UUID tenantId);

  int count(UUID tenantId);

  /** Oldest first. */
  List<SavedBranch> list(UUID tenantId, UUID afterOrNull, int limit);

  Optional<Versioned> find(UUID tenantId, UUID id);

  void create(UUID tenantId, UUID id, BranchDetails details);

  /** False when that version is not the current one. */
  boolean replace(UUID tenantId, UUID id, int version, BranchDetails details);

  void close(UUID tenantId, UUID id);
}

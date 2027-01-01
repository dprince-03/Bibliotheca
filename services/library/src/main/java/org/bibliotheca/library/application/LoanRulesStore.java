package org.bibliotheca.library.application;

import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.domain.LoanRules;

public interface LoanRulesStore {

  record Versioned(LoanRules rules, int version) {}

  Optional<Versioned> find(UUID tenantId);

  /** The first change. False when someone else was first. */
  boolean create(UUID tenantId, LoanRules rules);

  /** False when that version is not the current one. */
  boolean replace(UUID tenantId, int version, LoanRules rules);
}

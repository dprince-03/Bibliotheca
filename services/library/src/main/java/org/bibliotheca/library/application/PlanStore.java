package org.bibliotheca.library.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.domain.Plan;

public interface PlanStore {

  /**
   * @param periodEndAt null for a plan that does not end
   */
  record Current(Plan plan, String status, Instant periodEndAt) {}

  Optional<Current> find(UUID tenantId);

  /** Makes it the active plan, with no end. False when it was already. */
  boolean activate(UUID tenantId, Plan plan);
}

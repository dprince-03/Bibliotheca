package org.bibliotheca.library.application;

import java.util.UUID;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Plan;
import org.bibliotheca.library.domain.TenantType;

/** What library tells other services. Call inside the change's transaction. */
public interface LibraryEvents {

  void applicationDecided(
      UUID tenantId, TenantType type, Decision.Outcome outcome, UUID ownerAccountId);

  /**
   * @param status such as {@code active}
   */
  void planChanged(UUID tenantId, Plan plan, String status);

  /**
   * What other people see of it changed: it was approved, or a branch opened, changed or closed.
   */
  void tenantChanged(UUID tenantId);

  void invitationAccepted(UUID tenantId, UUID invitationId, UUID accountId, String role);
}

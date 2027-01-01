package org.bibliotheca.users.application;

import java.util.UUID;

/**
 * Sensitive actions, sent to audit as {@code audit.action.recorded.v1} through the outbox, in the
 * caller's transaction (docs/SECURITY_AND_PRIVACY.md, "Audit"). IDs and codes only.
 */
public interface AuditTrail {

  /** Something a signed-in person did, to their own account. */
  void byPerson(String action, UUID accountId);

  /**
   * A role given or taken away.
   *
   * @param byOrNull the person who did it, or null for users itself
   */
  void role(String action, UUID byOrNull, UUID tenantId, UUID grantId);

  /** Something users did on its own, such as erasing an account after the wait. */
  void byService(String action, UUID accountId);
}

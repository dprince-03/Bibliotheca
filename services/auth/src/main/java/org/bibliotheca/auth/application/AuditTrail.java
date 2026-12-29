package org.bibliotheca.auth.application;

import java.util.UUID;

/**
 * Sensitive actions, sent to audit as {@code audit.action.recorded.v1} through the outbox, in the
 * caller's transaction (docs/SECURITY_AND_PRIVACY.md, "Audit"). IDs and codes only.
 */
public interface AuditTrail {

  /**
   * @param action such as {@code auth.mfa.enabled}
   * @param actor the account that did it
   */
  void recorded(String action, UUID actor);

  /** The same, for an action in one tenant: the tenant goes in the event's envelope. */
  void recorded(String action, UUID actor, UUID tenantId);
}

package org.bibliotheca.files.application;

import java.util.UUID;

/** Sensitive actions, for audit. IDs and codes only. Call inside the change's transaction. */
public interface AuditTrail {

  /**
   * @param action such as {@code files.link.created}
   * @param reasonCode or null
   */
  void byPerson(
      String action,
      UUID accountId,
      UUID tenantIdOrNull,
      String targetType,
      UUID targetId,
      String reasonCode);
}

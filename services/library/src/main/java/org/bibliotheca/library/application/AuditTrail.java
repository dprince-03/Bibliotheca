package org.bibliotheca.library.application;

import java.util.UUID;

/** Sensitive actions, for audit. IDs and codes only. Call inside the change's transaction. */
public interface AuditTrail {

  /**
   * @param action such as {@code library.application.rejected}
   * @param reasonCode or null
   */
  void byPerson(
      String action,
      UUID accountId,
      UUID tenantId,
      String targetType,
      UUID targetId,
      String reasonCode);
}

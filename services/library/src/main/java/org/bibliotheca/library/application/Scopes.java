package org.bibliotheca.library.application;

import java.util.UUID;

/**
 * What the current transaction may see beyond its caller's own tenant and account. Row-level
 * security reads these (V1__baseline.sql); they end with the transaction. Call only inside one.
 */
public interface Scopes {

  /** Every application. Only after checking the platform staff role. */
  void review();

  /** Approved libraries and their open branches. */
  void publicPages();

  /** As this account, for work that no token started. */
  void account(UUID accountId);

  /** As this tenant, once something else proved the right to see it. */
  void tenant(UUID tenantId);

  /** The one invitation with this token hash. */
  void invitation(byte[] tokenHash);

  /** Every invitation, to remove old ones. */
  void sweep();
}

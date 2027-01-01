package org.bibliotheca.users.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Roles in organisations. Row-level security limits each transaction to its tenant or person. */
public interface RoleGrants {

  record Grant(
      UUID id, UUID tenantId, UUID accountId, String displayName, String role, Instant grantedAt) {}

  /** Makes this transaction act as the tenant, once something else proved the right to. */
  void actAs(UUID tenantId);

  /** Makes this transaction act as the person, for work no token started. */
  void actFor(UUID accountId);

  /** Makes this transaction the only one changing who works there. */
  void lockTenant(UUID tenantId);

  /**
   * @return false if the person already has it
   */
  boolean grant(
      UUID id, UUID tenantId, UUID accountId, String role, UUID grantedByOrNull, Instant now);

  /** An open grant this transaction may see. */
  Optional<Grant> find(UUID id);

  void revoke(UUID id, UUID revokedBy, Instant now);

  int holders(UUID tenantId, String role);

  boolean worksThere(UUID tenantId, UUID accountId);

  /** Oldest first. */
  List<Grant> in(UUID tenantId, UUID afterOrNull, int limit);

  List<Grant> of(UUID accountId);

  /** Every row about the person, for erasure. */
  void deleteAll(UUID accountId);
}

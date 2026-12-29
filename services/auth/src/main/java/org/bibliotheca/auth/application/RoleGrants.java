package org.bibliotheca.auth.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * auth's copy of the roles people hold in tenants, kept from {@code users.role.granted.v1} and
 * {@code users.role.revoked.v1}. users owns the grants; auth reads only its copy (CLAUDE.md rule
 * 2), to put roles in tokens (ACC-10).
 */
public interface RoleGrants {

  void grant(UUID accountId, UUID tenantId, String role);

  void revoke(UUID accountId, UUID tenantId, String role);

  /** The account's roles in one tenant, sorted; empty if none. */
  List<String> rolesIn(UUID accountId, UUID tenantId);

  /** Every tenant the account holds a role in, with its roles, for the account switcher. */
  Map<UUID, List<String>> all(UUID accountId);

  void deleteAll(UUID accountId);
}

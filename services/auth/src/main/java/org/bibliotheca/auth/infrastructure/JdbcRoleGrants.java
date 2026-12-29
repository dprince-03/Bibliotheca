package org.bibliotheca.auth.infrastructure;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.auth.application.RoleGrants;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcRoleGrants implements RoleGrants {

  private final JdbcTemplate jdbc;

  JdbcRoleGrants(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void grant(UUID accountId, UUID tenantId, String role) {
    jdbc.update(
        "insert into role_grants (account_id, tenant_id, role) values (?, ?, ?)"
            + " on conflict do nothing",
        accountId,
        tenantId,
        role);
  }

  @Override
  public void revoke(UUID accountId, UUID tenantId, String role) {
    jdbc.update(
        "delete from role_grants where account_id = ? and tenant_id = ? and role = ?",
        accountId,
        tenantId,
        role);
  }

  @Override
  public List<String> rolesIn(UUID accountId, UUID tenantId) {
    return jdbc.queryForList(
        "select role from role_grants where account_id = ? and tenant_id = ? order by role",
        String.class,
        accountId,
        tenantId);
  }

  @Override
  public Map<UUID, List<String>> all(UUID accountId) {
    Map<UUID, List<String>> byTenant = new LinkedHashMap<>();
    jdbc.query(
        "select tenant_id, role from role_grants where account_id = ? order by tenant_id, role",
        rs -> {
          byTenant
              .computeIfAbsent(rs.getObject("tenant_id", UUID.class), t -> new ArrayList<>())
              .add(rs.getString("role"));
        },
        accountId);
    return byTenant;
  }

  @Override
  public void deleteAll(UUID accountId) {
    jdbc.update("delete from role_grants where account_id = ?", accountId);
  }
}

package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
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
  public void grant(Grant g) {
    // The credential is locked, so an account being deleted now is either seen as gone here, or
    // deletes this row too (AccountLifecycle.deleted).
    jdbc.update(
        "insert into role_grants (id, account_id, tenant_id, role)"
            + " select ?, account_id, ?, ? from credentials where account_id = ? for key share"
            + " on conflict (id) do nothing",
        g.id(),
        g.tenantId(),
        g.role(),
        g.accountId());
  }

  @Override
  public void revoke(Grant g, Instant now) {
    jdbc.update(
        "insert into role_grants (id, account_id, tenant_id, role, revoked_at)"
            + " select ?, account_id, ?, ?, ? from credentials where account_id = ? for key share"
            + " on conflict (id) do update set revoked_at = excluded.revoked_at"
            + " where role_grants.revoked_at is null",
        g.id(),
        g.tenantId(),
        g.role(),
        Timestamp.from(now),
        g.accountId());
  }

  @Override
  public List<String> rolesIn(UUID accountId, UUID tenantId) {
    return jdbc.queryForList(
        "select distinct role from role_grants"
            + " where account_id = ? and tenant_id = ? and revoked_at is null order by role",
        String.class,
        accountId,
        tenantId);
  }

  @Override
  public Map<UUID, List<String>> all(UUID accountId) {
    Map<UUID, List<String>> byTenant = new LinkedHashMap<>();
    jdbc.query(
        "select distinct tenant_id, role from role_grants"
            + " where account_id = ? and revoked_at is null order by tenant_id, role",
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

package org.bibliotheca.users.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.platform.tenancy.TenantTransactionManager;
import org.bibliotheca.users.application.RoleGrants;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.support.TransactionSynchronizationManager;

@Repository
class JdbcRoleGrants implements RoleGrants {

  private static final String SELECT =
      "select g.id, g.tenant_id, g.account_id, p.display_name, g.role, g.granted_at"
          + " from role_grants g left join profiles p on p.account_id = g.account_id"
          + " where g.revoked_at is null";

  private final JdbcClient jdbc;

  JdbcRoleGrants(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void actAs(UUID tenantId) {
    set(TenantTransactionManager.TENANT_SETTING, tenantId);
  }

  @Override
  public void actFor(UUID accountId) {
    set(TenantTransactionManager.ACCOUNT_SETTING, accountId);
  }

  private void set(String setting, UUID value) {
    if (!TransactionSynchronizationManager.isActualTransactionActive()) {
      throw new IllegalStateException("It lasts for one transaction, and there is none");
    }
    jdbc.sql("select set_config(?, ?, true)")
        .param(setting)
        .param(value.toString())
        .query()
        .singleValue();
  }

  @Override
  public void lockTenant(UUID tenantId) {
    jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
        .param("roles:" + tenantId)
        .query()
        .listOfRows();
  }

  @Override
  public boolean grant(
      UUID id, UUID tenantId, UUID accountId, String role, UUID grantedBy, Instant now) {
    return jdbc.sql(
                "insert into role_grants (id, tenant_id, account_id, role, granted_at, granted_by)"
                    + " values (:id, :tenant, :account, :role, :at, :by)"
                    + " on conflict (tenant_id, account_id, role) where revoked_at is null"
                    + " do nothing")
            .param("id", id)
            .param("tenant", tenantId)
            .param("account", accountId)
            .param("role", role)
            .param("at", utc(now))
            .param("by", grantedBy, Types.OTHER)
            .update()
        == 1;
  }

  @Override
  public Optional<Grant> find(UUID id) {
    return jdbc.sql(SELECT + " and g.id = ?").param(id).query(JdbcRoleGrants::read).optional();
  }

  @Override
  public void revoke(UUID id, UUID revokedBy, Instant now) {
    jdbc.sql("update role_grants set revoked_at = ?, revoked_by = ? where id = ?")
        .param(utc(now))
        .param(revokedBy)
        .param(id)
        .update();
  }

  @Override
  public int holders(UUID tenantId, String role) {
    return jdbc.sql(
            "select count(*) from role_grants"
                + " where tenant_id = ? and role = ? and revoked_at is null")
        .param(tenantId)
        .param(role)
        .query(Integer.class)
        .single();
  }

  @Override
  public boolean worksThere(UUID tenantId, UUID accountId) {
    return jdbc.sql(
            "select exists (select 1 from role_grants"
                + " where tenant_id = ? and account_id = ? and revoked_at is null)")
        .param(tenantId)
        .param(accountId)
        .query(Boolean.class)
        .single();
  }

  @Override
  public List<Grant> in(UUID tenantId, UUID after, int limit) {
    return jdbc.sql(
            SELECT
                + " and g.tenant_id = :tenant and (:after::uuid is null or g.id > :after)"
                + " order by g.id limit :limit")
        .param("tenant", tenantId)
        .param("after", after, Types.OTHER)
        .param("limit", limit)
        .query(JdbcRoleGrants::read)
        .list();
  }

  @Override
  public List<Grant> of(UUID accountId) {
    return jdbc.sql(SELECT + " and g.account_id = ? order by g.id")
        .param(accountId)
        .query(JdbcRoleGrants::read)
        .list();
  }

  @Override
  public void deleteAll(UUID accountId) {
    jdbc.sql("delete from role_grants where account_id = ?").param(accountId).update();
  }

  private static Grant read(ResultSet row, int n) throws SQLException {
    return new Grant(
        row.getObject("id", UUID.class),
        row.getObject("tenant_id", UUID.class),
        row.getObject("account_id", UUID.class),
        row.getString("display_name"),
        row.getString("role"),
        row.getObject("granted_at", OffsetDateTime.class).toInstant());
  }

  private static OffsetDateTime utc(Instant at) {
    return at.atOffset(ZoneOffset.UTC);
  }
}

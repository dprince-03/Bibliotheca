package org.bibliotheca.library.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.InvitationStore;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcInvitations implements InvitationStore {

  private static final String OPEN = " and accepted_at is null and revoked_at is null";

  private final JdbcClient jdbc;

  JdbcInvitations(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void lock(UUID tenantId) {
    jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
        .param("invitations:" + tenantId)
        .query()
        .listOfRows();
  }

  @Override
  public int sentSince(UUID tenantId, Instant since) {
    return jdbc.sql("select count(*) from staff_invitations where tenant_id = ? and created_at > ?")
        .param(tenantId)
        .param(JdbcApplications.utc(since))
        .query(Integer.class)
        .single();
  }

  @Override
  public int sentSince(UUID tenantId, byte[] emailHash, Instant since) {
    return jdbc.sql(
            "select count(*) from staff_invitations"
                + " where tenant_id = ? and email_hash = ? and created_at > ?")
        .param(tenantId)
        .param(emailHash)
        .param(JdbcApplications.utc(since))
        .query(Integer.class)
        .single();
  }

  @Override
  public void revokeOpen(UUID tenantId, byte[] emailHash, Instant now) {
    jdbc.sql(
            "update staff_invitations set revoked_at = ? where tenant_id = ? and email_hash = ?"
                + OPEN)
        .param(JdbcApplications.utc(now))
        .param(tenantId)
        .param(emailHash)
        .update();
  }

  @Override
  public void reopen(UUID tenantId, byte[] emailHash, Instant revokedAt) {
    jdbc.sql(
            "update staff_invitations set revoked_at = null"
                + " where tenant_id = :tenant and email_hash = :hash and revoked_at = :at"
                + " and accepted_at is null and not exists (select 1 from staff_invitations"
                + " where tenant_id = :tenant and email_hash = :hash"
                + OPEN
                + ")")
        .param("tenant", tenantId)
        .param("hash", emailHash)
        .param("at", JdbcApplications.utc(revokedAt))
        .update();
  }

  @Override
  public void create(Invitation i, byte[] emailHash, byte[] tokenHash, UUID invitedBy) {
    jdbc.sql(
            "insert into staff_invitations (id, tenant_id, role, email_hash, email_hint,"
                + " token_hash, invited_by, created_at, expires_at)"
                + " values (?, ?, ?, ?, ?, ?, ?, ?, ?)")
        .param(i.id())
        .param(i.tenantId())
        .param(i.role())
        .param(emailHash)
        .param(i.emailHint())
        .param(tokenHash)
        .param(invitedBy)
        .param(JdbcApplications.utc(i.createdAt()))
        .param(JdbcApplications.utc(i.expiresAt()))
        .update();
  }

  @Override
  public void delete(UUID tenantId, UUID id) {
    jdbc.sql("delete from staff_invitations where tenant_id = ? and id = ?")
        .param(tenantId)
        .param(id)
        .update();
  }

  @Override
  public List<Invitation> list(UUID tenantId, UUID beforeOrNull, int limit) {
    return jdbc.sql(
            "select * from staff_invitations where tenant_id = :tenant"
                + " and (:before::uuid is null or id < :before) order by id desc limit :limit")
        .param("tenant", tenantId)
        .param("before", beforeOrNull, Types.OTHER)
        .param("limit", limit)
        .query(JdbcInvitations::read)
        .list();
  }

  @Override
  public boolean revoke(UUID tenantId, UUID id, Instant now) {
    return jdbc.sql(
                "update staff_invitations set revoked_at = :now"
                    + " where tenant_id = :tenant and id = :id and expires_at > :now"
                    + OPEN)
            .param("now", JdbcApplications.utc(now))
            .param("tenant", tenantId)
            .param("id", id)
            .update()
        == 1;
  }

  @Override
  public Optional<Invitation> byToken(byte[] tokenHash) {
    return jdbc.sql("select * from staff_invitations where token_hash = ?")
        .param(tokenHash)
        .query(JdbcInvitations::read)
        .optional();
  }

  @Override
  public boolean accept(UUID tenantId, UUID id, UUID accountId, Instant now) {
    return jdbc.sql(
                "update staff_invitations set accepted_at = :now, accepted_by = :account"
                    + " where tenant_id = :tenant and id = :id and expires_at > :now"
                    + OPEN)
            .param("now", JdbcApplications.utc(now))
            .param("account", accountId)
            .param("tenant", tenantId)
            .param("id", id)
            .update()
        == 1;
  }

  @Override
  public int deleteEndedBefore(Instant time) {
    return jdbc.sql(
            "delete from staff_invitations"
                + " where least(expires_at, accepted_at, revoked_at) < ?")
        .param(JdbcApplications.utc(time))
        .update();
  }

  private static Invitation read(ResultSet row, int n) throws SQLException {
    return new Invitation(
        row.getObject("id", UUID.class),
        row.getObject("tenant_id", UUID.class),
        row.getString("role"),
        row.getString("email_hint"),
        JdbcApplications.instant(row, "created_at"),
        JdbcApplications.instant(row, "expires_at"),
        row.getObject("accepted_by", UUID.class),
        row.getObject("revoked_at") != null);
  }
}

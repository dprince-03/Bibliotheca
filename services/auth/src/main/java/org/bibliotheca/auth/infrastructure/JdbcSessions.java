package org.bibliotheca.auth.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.SessionStore;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcSessions implements SessionStore {

  private final JdbcTemplate jdbc;

  JdbcSessions(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void create(Session session, byte[] refreshTokenHash) {
    jdbc.update(
        "insert into sessions (id, account_id, created_at, last_used_at, two_step, device_name)"
            + " values (?, ?, ?, ?, ?, ?)",
        session.id(),
        session.accountId(),
        Timestamp.from(session.createdAt()),
        Timestamp.from(session.lastUsedAt()),
        session.twoStep(),
        session.deviceName());
    jdbc.update(
        "insert into refresh_tokens (token_hash, session_id, issued_at) values (?, ?, ?)",
        refreshTokenHash,
        session.id(),
        Timestamp.from(session.createdAt()));
  }

  @Override
  public Optional<RefreshToken> lockByRefreshToken(byte[] hash) {
    // Both rows are locked. With only the session locked, a refresh that waited for another would
    // still read the token as it was before, unused, and one token would work many times.
    return jdbc
        .query(
            "select s.id, s.account_id, s.created_at, s.last_used_at, s.ended_at, s.two_step,"
                + " s.device_name, s.tenant_id, t.used_at"
                + " from refresh_tokens t join sessions s on s.id = t.session_id"
                + " where t.token_hash = ? for update",
            (rs, n) -> new RefreshToken(session(rs), instant(rs, "used_at")),
            hash)
        .stream()
        .findFirst();
  }

  @Override
  public void rotate(UUID sessionId, byte[] oldHash, byte[] newHash, Instant now) {
    Timestamp at = Timestamp.from(now);
    jdbc.update("update refresh_tokens set used_at = ? where token_hash = ?", at, oldHash);
    jdbc.update(
        "insert into refresh_tokens (token_hash, session_id, issued_at) values (?, ?, ?)",
        newHash,
        sessionId,
        at);
    jdbc.update("update sessions set last_used_at = ? where id = ?", at, sessionId);
  }

  @Override
  public void end(UUID sessionId, EndReason reason, Instant now) {
    jdbc.update(
        "update sessions set ended_at = ?, end_reason = ? where id = ? and ended_at is null",
        Timestamp.from(now),
        code(reason),
        sessionId);
  }

  @Override
  public void endOwned(UUID sessionId, UUID accountId, EndReason reason, Instant now) {
    jdbc.update(
        "update sessions set ended_at = ?, end_reason = ?"
            + " where id = ? and account_id = ? and ended_at is null",
        Timestamp.from(now),
        code(reason),
        sessionId,
        accountId);
  }

  @Override
  public void endAll(UUID accountId, EndReason reason, Instant now) {
    jdbc.update(
        "update sessions set ended_at = ?, end_reason = ? where account_id = ? and ended_at is null",
        Timestamp.from(now),
        code(reason),
        accountId);
  }

  @Override
  public void endAllExcept(UUID accountId, UUID keep, EndReason reason, Instant now) {
    jdbc.update(
        "update sessions set ended_at = ?, end_reason = ? where account_id = ? and id <> ?"
            + " and ended_at is null",
        Timestamp.from(now),
        code(reason),
        accountId,
        keep);
  }

  @Override
  public List<Session> active(UUID accountId) {
    return jdbc.query(
        "select id, account_id, created_at, last_used_at, ended_at, two_step, device_name,"
            + " tenant_id from sessions where account_id = ? and ended_at is null"
            + " order by last_used_at desc limit 100",
        (rs, n) -> session(rs),
        accountId);
  }

  @Override
  public Optional<Session> lock(UUID sessionId) {
    return jdbc
        .query(
            "select id, account_id, created_at, last_used_at, ended_at, two_step, device_name,"
                + " tenant_id from sessions where id = ? for update",
            (rs, n) -> session(rs),
            sessionId)
        .stream()
        .findFirst();
  }

  @Override
  public void setTenant(UUID sessionId, UUID tenantIdOrNull) {
    jdbc.update("update sessions set tenant_id = ? where id = ?", tenantIdOrNull, sessionId);
  }

  @Override
  public void endTwoStep(UUID accountId) {
    jdbc.update(
        "update sessions set two_step = false, tenant_id = null"
            + " where account_id = ? and ended_at is null",
        accountId);
  }

  @Override
  public void deleteAll(UUID accountId) {
    jdbc.update("delete from sessions where account_id = ?", accountId); // tokens cascade
  }

  private static String code(EndReason reason) {
    return reason.name().toLowerCase(Locale.ROOT);
  }

  private static Session session(ResultSet rs) throws SQLException {
    return new Session(
        rs.getObject("id", UUID.class),
        rs.getObject("account_id", UUID.class),
        instant(rs, "created_at"),
        instant(rs, "last_used_at"),
        instant(rs, "ended_at"),
        rs.getBoolean("two_step"),
        rs.getString("device_name"),
        rs.getObject("tenant_id", UUID.class));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp value = rs.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}

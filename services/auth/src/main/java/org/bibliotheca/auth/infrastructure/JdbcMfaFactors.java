package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.MfaFactors;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

/** Secrets are sealed with the master key and bound to their account (ADR 0021). */
@Repository
class JdbcMfaFactors implements MfaFactors {

  private final JdbcTemplate jdbc;
  private final SecretBox box;

  JdbcMfaFactors(JdbcTemplate jdbc, SecretBox box) {
    this.jdbc = jdbc;
    this.box = box;
  }

  @Override
  public Optional<Factor> lock(UUID accountId) {
    return jdbc
        .query(
            "select secret_sealed, confirmed_at, last_used_step from mfa_factors"
                + " where account_id = ? for update",
            (rs, n) -> {
              Timestamp confirmed = rs.getTimestamp("confirmed_at");
              return new Factor(
                  accountId,
                  box.open(rs.getBytes("secret_sealed"), context(accountId)),
                  confirmed == null ? null : confirmed.toInstant(),
                  rs.getLong("last_used_step"));
            },
            accountId)
        .stream()
        .findFirst();
  }

  @Override
  public boolean on(UUID accountId) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "select exists (select 1 from mfa_factors where account_id = ?"
                + " and confirmed_at is not null)",
            Boolean.class,
            accountId));
  }

  @Override
  public void savePending(UUID accountId, byte[] secret) {
    jdbc.update(
        "insert into mfa_factors (account_id, secret_sealed) values (?, ?)"
            + " on conflict (account_id) do update set secret_sealed = excluded.secret_sealed,"
            + " created_at = now() where mfa_factors.confirmed_at is null",
        accountId,
        box.seal(secret, context(accountId)));
  }

  @Override
  public void confirm(UUID accountId, Instant at, long step) {
    jdbc.update(
        "update mfa_factors set confirmed_at = ?, last_used_step = ? where account_id = ?",
        Timestamp.from(at),
        step,
        accountId);
  }

  @Override
  public void useStep(UUID accountId, long step) {
    jdbc.update(
        "update mfa_factors set last_used_step = greatest(last_used_step, ?) where account_id = ?",
        step,
        accountId);
  }

  @Override
  public void remove(UUID accountId) {
    jdbc.update("delete from backup_codes where account_id = ?", accountId);
    jdbc.update("delete from mfa_factors where account_id = ?", accountId);
  }

  @Override
  public void replaceBackupCodes(UUID accountId, List<byte[]> hashes) {
    jdbc.update("delete from backup_codes where account_id = ?", accountId);
    jdbc.batchUpdate(
        "insert into backup_codes (code_hash, account_id) values (?, ?)",
        hashes.stream().map(h -> new Object[] {h, accountId}).toList());
  }

  @Override
  public boolean useBackupCode(UUID accountId, byte[] hash, Instant now) {
    return jdbc.update(
            "update backup_codes set used_at = ? where code_hash = ? and account_id = ?"
                + " and used_at is null",
            Timestamp.from(now),
            hash,
            accountId)
        == 1;
  }

  @Override
  public int backupCodesLeft(UUID accountId) {
    Integer left =
        jdbc.queryForObject(
            "select count(*)::int from backup_codes where account_id = ? and used_at is null",
            Integer.class,
            accountId);
    return left == null ? 0 : left;
  }

  private static String context(UUID accountId) {
    return "mfa_factors:" + accountId;
  }
}

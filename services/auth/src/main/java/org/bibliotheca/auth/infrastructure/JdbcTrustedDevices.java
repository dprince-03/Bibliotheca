package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.auth.application.TrustedDevices;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcTrustedDevices implements TrustedDevices {

  private final JdbcTemplate jdbc;

  JdbcTrustedDevices(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void add(byte[] tokenHash, UUID accountId, Instant expiresAt) {
    jdbc.update(
        "insert into trusted_devices (token_hash, account_id, expires_at) values (?, ?, ?)",
        tokenHash,
        accountId,
        Timestamp.from(expiresAt));
  }

  @Override
  public boolean trusts(UUID accountId, byte[] tokenHash, Instant now) {
    return Boolean.TRUE.equals(
        jdbc.queryForObject(
            "select exists (select 1 from trusted_devices"
                + " where token_hash = ? and account_id = ? and expires_at > ?)",
            Boolean.class,
            tokenHash,
            accountId,
            Timestamp.from(now)));
  }

  @Override
  public void forgetAll(UUID accountId) {
    jdbc.update("delete from trusted_devices where account_id = ?", accountId);
  }
}

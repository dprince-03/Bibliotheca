package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.ResetLinks;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcResetLinks implements ResetLinks {

  private final JdbcTemplate jdbc;

  JdbcResetLinks(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void replace(UUID accountId, byte[] tokenHash, Instant expiresAt) {
    jdbc.update("delete from password_resets where account_id = ? and used_at is null", accountId);
    jdbc.update(
        "insert into password_resets (token_hash, account_id, expires_at) values (?, ?, ?)",
        tokenHash,
        accountId,
        Timestamp.from(expiresAt));
  }

  @Override
  public Optional<UUID> use(byte[] tokenHash, Instant now) {
    // One statement: two submits at once cannot both use the link.
    return jdbc
        .query(
            "update password_resets set used_at = ? where token_hash = ? and used_at is null"
                + " and expires_at > ? returning account_id",
            (rs, n) -> rs.getObject("account_id", UUID.class),
            Timestamp.from(now),
            tokenHash,
            Timestamp.from(now))
        .stream()
        .findFirst();
  }
}

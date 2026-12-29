package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.MfaChallenges;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcMfaChallenges implements MfaChallenges {

  private final JdbcTemplate jdbc;

  JdbcMfaChallenges(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void create(byte[] tokenHash, UUID accountId, Instant expiresAt) {
    jdbc.update(
        "insert into mfa_challenges (token_hash, account_id, expires_at) values (?, ?, ?)",
        tokenHash,
        accountId,
        Timestamp.from(expiresAt));
  }

  @Override
  public Optional<Challenge> lock(byte[] tokenHash) {
    return jdbc
        .query(
            "select account_id, expires_at, attempts, used_at from mfa_challenges"
                + " where token_hash = ? for update",
            (rs, n) -> {
              Timestamp used = rs.getTimestamp("used_at");
              return new Challenge(
                  rs.getObject("account_id", UUID.class),
                  rs.getTimestamp("expires_at").toInstant(),
                  rs.getInt("attempts"),
                  used == null ? null : used.toInstant());
            },
            tokenHash)
        .stream()
        .findFirst();
  }

  @Override
  public void recordFailure(byte[] tokenHash) {
    jdbc.update(
        "update mfa_challenges set attempts = attempts + 1 where token_hash = ?", tokenHash);
  }

  @Override
  public void markUsed(byte[] tokenHash, Instant at) {
    jdbc.update(
        "update mfa_challenges set used_at = ? where token_hash = ?",
        Timestamp.from(at),
        tokenHash);
  }

  @Override
  public void endAll(UUID accountId) {
    jdbc.update("delete from mfa_challenges where account_id = ? and used_at is null", accountId);
  }
}

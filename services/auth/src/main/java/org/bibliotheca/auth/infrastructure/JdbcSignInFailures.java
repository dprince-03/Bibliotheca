package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import org.bibliotheca.auth.application.SignInFailures;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcSignInFailures implements SignInFailures {

  private final JdbcTemplate jdbc;

  JdbcSignInFailures(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public SignInThrottle.Failures lock(byte[] addressHash) {
    // The row exists from here on, so concurrent guesses for one address queue on its lock.
    jdbc.update(
        "insert into sign_in_failures (address_hash) values (?) on conflict do nothing",
        addressHash);
    return jdbc.queryForObject(
        "select failures, first_failed_at, locked_until from sign_in_failures"
            + " where address_hash = ? for update",
        (rs, n) ->
            rs.getInt("failures") == 0 && rs.getTimestamp("locked_until") == null
                ? SignInThrottle.Failures.NONE
                : new SignInThrottle.Failures(
                    rs.getInt("failures"),
                    instant(rs.getTimestamp("first_failed_at")),
                    instant(rs.getTimestamp("locked_until"))),
        addressHash);
  }

  @Override
  public void save(byte[] addressHash, SignInThrottle.Failures failures) {
    jdbc.update(
        "update sign_in_failures set failures = ?, first_failed_at = ?, locked_until = ?"
            + " where address_hash = ?",
        failures.count(),
        timestamp(failures.firstAt()),
        timestamp(failures.lockedUntil()),
        addressHash);
  }

  @Override
  public void clear(byte[] addressHash) {
    jdbc.update("delete from sign_in_failures where address_hash = ?", addressHash);
  }

  private static Instant instant(Timestamp value) {
    return value == null ? null : value.toInstant();
  }

  private static Timestamp timestamp(Instant value) {
    return value == null ? null : Timestamp.from(value);
  }
}

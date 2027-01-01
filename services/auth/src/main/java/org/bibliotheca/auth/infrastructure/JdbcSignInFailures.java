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
    // One statement makes, locks and reads the row, so guesses for one address queue on its lock.
    // Reading it in a second statement would find nothing if a sign-in had just cleared it.
    return jdbc.queryForObject(
        "insert into sign_in_failures as f (address_hash) values (?)"
            + " on conflict (address_hash) do update set failures = f.failures"
            + " returning failures, first_failed_at, locked_until",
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

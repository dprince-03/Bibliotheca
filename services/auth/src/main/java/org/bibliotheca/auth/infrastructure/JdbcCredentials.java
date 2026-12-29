package org.bibliotheca.auth.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.Credentials;
import org.bibliotheca.auth.domain.EmailAddress;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCredentials implements Credentials {

  private static final String COLUMNS =
      "account_id, email, password_hash, email_verified_at, suspended_at";

  private final JdbcTemplate jdbc;

  JdbcCredentials(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean add(UUID accountId, EmailAddress email, String passwordHash) {
    // "do nothing" keeps the transaction usable when the address is taken (credentials_email).
    return jdbc.update(
            "insert into credentials (account_id, email, password_hash) values (?, ?, ?)"
                + " on conflict do nothing",
            accountId,
            email.value(),
            passwordHash)
        == 1;
  }

  @Override
  public Optional<Credential> byEmail(EmailAddress email) {
    return jdbc
        .query(
            "select " + COLUMNS + " from credentials where lower(email) = ?",
            (rs, n) -> credential(rs),
            email.key())
        .stream()
        .findFirst();
  }

  @Override
  public Optional<Credential> byAccount(UUID accountId) {
    return jdbc
        .query(
            "select " + COLUMNS + " from credentials where account_id = ?",
            (rs, n) -> credential(rs),
            accountId)
        .stream()
        .findFirst();
  }

  @Override
  public void markVerified(UUID accountId, Instant at) {
    jdbc.update(
        "update credentials set email_verified_at = coalesce(email_verified_at, ?), updated_at = ?"
            + " where account_id = ?",
        Timestamp.from(at),
        Timestamp.from(at),
        accountId);
  }

  @Override
  public void markSuspended(UUID accountId, Instant at) {
    jdbc.update(
        "update credentials set suspended_at = coalesce(suspended_at, ?), updated_at = ?"
            + " where account_id = ?",
        Timestamp.from(at),
        Timestamp.from(at),
        accountId);
  }

  @Override
  public void changePassword(UUID accountId, String passwordHash) {
    jdbc.update(
        "update credentials set password_hash = ? where account_id = ?", passwordHash, accountId);
  }

  @Override
  public void delete(UUID accountId) {
    jdbc.update("delete from credentials where account_id = ?", accountId); // links cascade
  }

  private static Credential credential(ResultSet rs) throws SQLException {
    return new Credential(
        rs.getObject("account_id", UUID.class),
        new EmailAddress(rs.getString("email")),
        rs.getString("password_hash"),
        instant(rs, "email_verified_at"),
        instant(rs, "suspended_at"));
  }

  private static Instant instant(ResultSet rs, String column) throws SQLException {
    Timestamp value = rs.getTimestamp(column);
    return value == null ? null : value.toInstant();
  }
}

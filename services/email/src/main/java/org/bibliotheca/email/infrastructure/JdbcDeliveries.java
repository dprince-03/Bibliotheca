package org.bibliotheca.email.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.email.application.Deliveries;
import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent.Reason;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcDeliveries implements Deliveries {

  private final JdbcTemplate jdbc;

  JdbcDeliveries(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean start(Email email) {
    // A failed email may be tried again: staff move its job back once the cause is fixed.
    return jdbc.update(
            """
            insert into deliveries (id, account_id, template, language, status, attempts)
            values (?, ?, ?, ?, 'trying', 1)
            on conflict (id) do update
              set status = 'trying', attempts = deliveries.attempts + 1, updated_at = now()
              where deliveries.status <> 'sent'
            """,
            email.id(),
            email.accountId(),
            email.template(),
            email.language())
        > 0;
  }

  @Override
  public void sent(UUID id) {
    jdbc.update(
        "update deliveries set status = 'sent', reason_code = null, updated_at = now()"
            + " where id = ?",
        id);
  }

  @Override
  public void retrying(UUID id, Reason reason) {
    jdbc.update(
        "update deliveries set reason_code = ?, updated_at = now() where id = ?",
        reason.name(),
        id);
  }

  @Override
  public void failed(UUID id, Reason reason) {
    jdbc.update(
        "update deliveries set status = 'failed', reason_code = ?, updated_at = now()"
            + " where id = ?",
        reason.name(),
        id);
  }

  @Override
  public void erase(UUID accountId) {
    jdbc.update("delete from deliveries where account_id = ?", accountId);
  }

  @Override
  public int removeBefore(Instant before) {
    return jdbc.update("delete from deliveries where created_at < ?", Timestamp.from(before));
  }
}

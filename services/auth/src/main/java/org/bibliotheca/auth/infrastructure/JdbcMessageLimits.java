package org.bibliotheca.auth.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.bibliotheca.auth.application.MessageLimits;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcMessageLimits implements MessageLimits {

  private final JdbcTemplate jdbc;

  JdbcMessageLimits(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean allow(UUID accountId, Type type, Instant now) {
    // One statement, so requests at the same moment are all counted.
    Integer sent =
        jdbc.queryForObject(
            "insert into message_counts as m (account_id, type, window_started_at, sent)"
                + " values (?, ?, ?, 1) on conflict (account_id, type) do update set"
                + " sent = case when m.window_started_at <= ? then 1"
                + " else least(m.sent + 1, ?) end,"
                + " window_started_at = case when m.window_started_at <= ?"
                + " then excluded.window_started_at else m.window_started_at end"
                + " returning sent",
            Integer.class,
            accountId,
            type.name().toLowerCase(Locale.ROOT),
            Timestamp.from(now),
            Timestamp.from(now.minus(WINDOW)),
            MAX + 1,
            Timestamp.from(now.minus(WINDOW)));
    return sent != null && sent <= MAX;
  }
}

package org.bibliotheca.users.infrastructure;

import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.users.application.People;
import org.bibliotheca.users.domain.AccountStatus;
import org.bibliotheca.users.domain.Preferences;
import org.bibliotheca.users.domain.Profile;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Repository;

@Repository
class JdbcPeople implements People {

  private final JdbcTemplate jdbc;

  JdbcPeople(JdbcTemplate jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public boolean create(UUID accountId) {
    boolean made =
        jdbc.update("insert into accounts (id) values (?) on conflict do nothing", accountId) == 1;
    if (made) {
      jdbc.update("insert into profiles (account_id) values (?)", accountId);
      jdbc.update("insert into preferences (account_id) values (?)", accountId);
    }
    return made;
  }

  @Override
  public Optional<Person> lock(UUID accountId) {
    // Left joins: a deleted account keeps its accounts row but no profile or preferences.
    return jdbc
        .query(
            "select a.status, p.display_name, p.language, p.country, s.low_data_mode, s.theme,"
                + " s.text_size, s.dyslexia_font, s.reduce_motion"
                + " from accounts a"
                + " left join profiles p on p.account_id = a.id"
                + " left join preferences s on s.account_id = a.id"
                + " where a.id = ? for update of a",
            (rs, n) ->
                new Person(
                    accountId,
                    AccountStatus.of(rs.getString("status")),
                    new Profile(
                        rs.getString("display_name"),
                        rs.getString("language"),
                        rs.getString("country")),
                    rs.getString("theme") == null
                        ? Preferences.DEFAULT
                        : new Preferences(
                            rs.getBoolean("low_data_mode"),
                            rs.getString("theme"),
                            rs.getString("text_size"),
                            rs.getBoolean("dyslexia_font"),
                            rs.getBoolean("reduce_motion"))),
            accountId)
        .stream()
        .findFirst();
  }

  @Override
  public void saveProfile(UUID accountId, Profile profile) {
    jdbc.update(
        "update profiles set display_name = ?, language = ?, country = ?, updated_at = now()"
            + " where account_id = ?",
        profile.displayName(),
        profile.language(),
        profile.country(),
        accountId);
  }

  @Override
  public Optional<Deletion> deletion(UUID accountId) {
    return jdbc
        .query(
            "select deletion_requested_at, erase_at from accounts"
                + " where id = ? and status = 'being_deleted'",
            (rs, n) ->
                new Deletion(
                    rs.getTimestamp("deletion_requested_at").toInstant(),
                    rs.getTimestamp("erase_at").toInstant()),
            accountId)
        .stream()
        .findFirst();
  }

  @Override
  public void startDeletion(UUID accountId, Instant requestedAt, Instant eraseAt) {
    jdbc.update(
        "update accounts set status_before_deletion = status, status = 'being_deleted',"
            + " deletion_requested_at = ?, erase_at = ?, status_changed_at = ? where id = ?",
        Timestamp.from(requestedAt),
        Timestamp.from(eraseAt),
        Timestamp.from(requestedAt),
        accountId);
  }

  @Override
  public void cancelDeletion(UUID accountId) {
    jdbc.update(
        "update accounts set status = status_before_deletion, status_before_deletion = null,"
            + " deletion_requested_at = null, erase_at = null, status_changed_at = now()"
            + " where id = ? and status = 'being_deleted'",
        accountId);
  }

  @Override
  public List<UUID> lockDueForErasure(Instant now, int limit) {
    return jdbc.queryForList(
        "select id from accounts where status = 'being_deleted' and erase_at <= ?"
            + " order by erase_at limit ? for update skip locked",
        UUID.class,
        Timestamp.from(now),
        limit);
  }

  @Override
  public void erase(UUID accountId) {
    jdbc.update("delete from profiles where account_id = ?", accountId);
    jdbc.update("delete from preferences where account_id = ?", accountId);
    jdbc.update(
        "update accounts set status = 'deleted', status_before_deletion = null, erase_at = null,"
            + " status_changed_at = now() where id = ?",
        accountId);
  }

  @Override
  public void savePreferences(UUID accountId, Preferences p) {
    jdbc.update(
        "update preferences set low_data_mode = ?, theme = ?, text_size = ?, dyslexia_font = ?,"
            + " reduce_motion = ?, updated_at = now() where account_id = ?",
        p.lowDataMode(),
        p.theme(),
        p.textSize(),
        p.dyslexiaFont(),
        p.reduceMotion(),
        accountId);
  }
}

package org.bibliotheca.files.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.files.application.FileStore;
import org.bibliotheca.files.application.StoredFile;
import org.bibliotheca.files.domain.FileStatus;
import org.bibliotheca.files.domain.Purpose;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcFiles implements FileStore {

  private final JdbcClient jdbc;

  JdbcFiles(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void lockAccount(UUID accountId) {
    jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
        .param("uploads:" + accountId)
        .query()
        .listOfRows();
  }

  @Override
  public int createdSince(UUID accountId, Instant since) {
    return jdbc.sql("select count(*) from files where account_id = ? and created_at > ?")
        .param(accountId)
        .param(utc(since))
        .query(Integer.class)
        .single();
  }

  @Override
  public void create(StoredFile f) {
    jdbc.sql(
            "insert into files (id, account_id, tenant_id, purpose, content_type, size_bytes,"
                + " created_at, upload_expires_at) values (?, ?, ?, ?, ?, ?, ?, ?)")
        .param(f.id())
        .param(f.accountId())
        .param(f.tenantId())
        .param(f.purpose().code())
        .param(f.contentType())
        .param(f.sizeBytes())
        .param(utc(f.createdAt()))
        .param(utc(f.uploadExpiresAt()))
        .update();
  }

  @Override
  public Optional<StoredFile> find(UUID id) {
    return jdbc.sql("select * from files where id = ? and status <> 'removed'")
        .param(id)
        .query(JdbcFiles::read)
        .optional();
  }

  @Override
  public boolean checking(UUID id, String scanKey, Instant nextScan) {
    return jdbc.sql(
                "update files set status = 'checking', scan_key = ?, uploaded_at = now(),"
                    + " next_scan_at = ?, scan_tries = 1 where id = ? and status = 'waiting'")
            .param(scanKey)
            .param(utc(nextScan))
            .param(id)
            .update()
        == 1;
  }

  @Override
  public boolean ready(UUID id, String scanKey, String sha256, Instant now) {
    return jdbc.sql(
                "update files set status = 'ready', sha256 = ?, decided_at = ?, next_scan_at = null"
                    + " where id = ? and status = 'checking' and scan_key = ?")
            .param(sha256)
            .param(utc(now))
            .param(id)
            .param(scanKey)
            .update()
        == 1;
  }

  @Override
  public boolean blocked(UUID id, String scanKey, String reasonCode, Instant now) {
    return jdbc.sql(
                "update files set status = 'blocked', reason_code = ?, decided_at = ?,"
                    + " next_scan_at = null"
                    + " where id = ? and status = 'checking' and scan_key = ?")
            .param(reasonCode)
            .param(utc(now))
            .param(id)
            .param(scanKey)
            .update()
        == 1;
  }

  @Override
  public boolean removeUnclaimed(UUID id, Instant now) {
    return jdbc.sql(
                "update files set status = 'removed', decided_at = ?, incoming_cleared = false, next_scan_at = null"
                    + " where id = ? and claimed_at is null and status <> 'removed'")
            .param(utc(now))
            .param(id)
            .update()
        == 1;
  }

  @Override
  public boolean claim(UUID id, Instant now) {
    return jdbc.sql(
                "update files set claimed_at = coalesce(claimed_at, ?)"
                    + " where id = ? and status = 'ready'")
            .param(utc(now))
            .param(id)
            .update()
        == 1;
  }

  @Override
  public void remove(UUID id, Instant now) {
    jdbc.sql(
            "update files set status = 'removed', decided_at = ?, incoming_cleared = false,"
                + " next_scan_at = null where id = ? and status <> 'removed'")
        .param(utc(now))
        .param(id)
        .update();
  }

  @Override
  public int removeUnclaimedOf(UUID accountId, Instant now) {
    return jdbc.sql(
            "update files set status = 'removed', decided_at = ?, incoming_cleared = false, next_scan_at = null"
                + " where account_id = ? and claimed_at is null and status <> 'removed'")
        .param(utc(now))
        .param(accountId)
        .update();
  }

  @Override
  public List<StoredFile> scansDue(Instant now, int limit) {
    // 20 minutes, 40, and so on to a day. The first job usually still waits in the queue.
    return jdbc.sql(
            "update files set scan_tries = scan_tries + 1, next_scan_at = :now::timestamptz"
                + " + least(interval '10 minutes' * power(2, least(scan_tries, 10)),"
                + " interval '1 day') where id in (select id from files"
                + " where status = 'checking' and next_scan_at <= :now order by next_scan_at"
                + " limit :limit for update skip locked) returning *")
        .param("now", utc(now))
        .param("limit", limit)
        .query(JdbcFiles::read)
        .list();
  }

  @Override
  public int removeOld(
      Instant unfinishedBefore, Instant blockedBefore, Instant unclaimedBefore, Instant now) {
    return jdbc.sql(
            "update files set status = 'removed', decided_at = :now, incoming_cleared = false where"
                + " (status = 'waiting' and upload_expires_at < :unfinished)"
                + " or (status = 'blocked' and decided_at < :blocked)"
                + " or (status = 'ready' and claimed_at is null and decided_at < :unclaimed)")
        .param("now", utc(now))
        .param("unfinished", utc(unfinishedBefore))
        .param("blocked", utc(blockedBefore))
        .param("unclaimed", utc(unclaimedBefore))
        .update();
  }

  @Override
  public List<StoredFile> toClear(Instant linkDeadBefore, int limit) {
    return jdbc.sql(
            "select * from files where"
                + " (not incoming_cleared and (status = 'removed' or upload_expires_at < :dead))"
                + " or (status in ('ready', 'blocked') and scan_key is not null)"
                + " order by cleared_at nulls first limit :limit")
        .param("dead", utc(linkDeadBefore))
        .param("limit", limit)
        .query(JdbcFiles::read)
        .list();
  }

  @Override
  public void cleared(UUID id, boolean incomingToo) {
    jdbc.sql(
            "update files set incoming_cleared = incoming_cleared or :incoming, cleared_at = now(),"
                + " scan_key = case when status = 'checking' then scan_key end where id = :id")
        .param("incoming", incomingToo)
        .param("id", id)
        .update();
  }

  @Override
  public int deleteCleared(Instant createdBefore) {
    return jdbc.sql(
            "delete from files where status = 'removed' and incoming_cleared and created_at < ?")
        .param(utc(createdBefore))
        .update();
  }

  @Override
  public Optional<Instant> oldestUnanswered() {
    return Optional.ofNullable(
        jdbc.sql("select min(uploaded_at) at from files where status = 'checking'")
            .query((row, n) -> instant(row, "at"))
            .list()
            .getFirst());
  }

  private static StoredFile read(ResultSet row, int n) throws SQLException {
    return new StoredFile(
        row.getObject("id", UUID.class),
        row.getObject("account_id", UUID.class),
        row.getObject("tenant_id", UUID.class),
        Purpose.parse(row.getString("purpose")),
        row.getString("content_type"),
        row.getLong("size_bytes"),
        FileStatus.parse(row.getString("status")),
        row.getString("reason_code"),
        row.getString("scan_key"),
        instant(row, "created_at"),
        instant(row, "upload_expires_at"),
        instant(row, "claimed_at"));
  }

  private static Instant instant(ResultSet row, String column) throws SQLException {
    OffsetDateTime at = row.getObject(column, OffsetDateTime.class);
    return at == null ? null : at.toInstant();
  }

  private static OffsetDateTime utc(Instant at) {
    return at.atOffset(ZoneOffset.UTC);
  }
}

package org.bibliotheca.library.infrastructure;

import static org.bibliotheca.library.infrastructure.JdbcApplications.utc;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.DocumentStore;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcDocuments implements DocumentStore {

  private final JdbcClient jdbc;

  JdbcDocuments(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public void releaseLater(UUID accountId, Collection<UUID> files, Instant due) {
    for (UUID file : files.stream().sorted().toList()) { // one order, so two can never deadlock
      jdbc.sql(
              "insert into document_releases (file_id, account_id, due_at) values (?, ?, ?)"
                  + " on conflict (file_id, account_id) do update"
                  + " set due_at = excluded.due_at, tries = 0")
          .param(file)
          .param(accountId)
          .param(utc(due))
          .update();
    }
  }

  @Override
  public void claimed(UUID applicationId, UUID accountId, Collection<UUID> files, Instant now) {
    for (UUID file : files.stream().sorted().toList()) {
      int saved =
          jdbc.sql(
                  "update application_documents set claimed_at = coalesce(claimed_at, ?)"
                      + " where application_id = ? and file_id = ?")
              .param(utc(now))
              .param(applicationId)
              .param(file)
              .update();
      if (saved == 1) {
        jdbc.sql("delete from document_releases where file_id = ? and account_id = ?")
            .param(file)
            .param(accountId)
            .update();
      }
    }
  }

  @Override
  public List<UUID> claimedIn(UUID applicationId) {
    return jdbc.sql(
            "select file_id from application_documents"
                + " where application_id = ? and claimed_at is not null")
        .param(applicationId)
        .query(UUID.class)
        .list();
  }

  @Override
  public List<UUID> claimedUnapproved(UUID accountId) {
    return jdbc.sql(
            "select d.file_id from application_documents d join tenants t on t.id = d.tenant_id"
                + " where t.created_by = ? and t.status <> 'approved'"
                + " and d.claimed_at is not null")
        .param(accountId)
        .query(UUID.class)
        .list();
  }

  @Override
  public Optional<Release> nextRelease(Instant now) {
    return jdbc.sql(
            "select file_id, account_id, tries from document_releases where due_at <= ?"
                + " order by due_at limit 1 for update skip locked")
        .param(utc(now))
        .query((row, n) ->
            new Release(
                row.getObject("file_id", UUID.class),
                row.getObject("account_id", UUID.class),
                row.getInt("tries")))
        .optional();
  }

  @Override
  public boolean inUse(UUID file) {
    return jdbc.sql(
            "select exists (select 1 from application_documents"
                + " where file_id = ? and claimed_at is not null)")
        .param(file)
        .query(Boolean.class)
        .single();
  }

  @Override
  public void released(Release release) {
    jdbc.sql("delete from document_releases where file_id = ? and account_id = ?")
        .param(release.fileId())
        .param(release.accountId())
        .update();
  }

  @Override
  public void tryAgain(Release release, Instant due) {
    jdbc.sql(
            "update document_releases set due_at = ?, tries = tries + 1"
                + " where file_id = ? and account_id = ?")
        .param(utc(due))
        .param(release.fileId())
        .param(release.accountId())
        .update();
  }

  @Override
  public boolean readable(UUID file, UUID accountId, boolean reviewer) {
    return jdbc.sql(
            "select exists (select 1 from application_documents d"
                + " join applications a on a.id = d.application_id"
                + " join tenants t on t.id = a.tenant_id"
                + " where d.file_id = :file and d.claimed_at is not null"
                + " and (t.created_by = :account or (:reviewer and a.submitted_at is not null)))")
        .param("file", file)
        .param("account", accountId)
        .param("reviewer", reviewer)
        .query(Boolean.class)
        .single();
  }
}

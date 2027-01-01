package org.bibliotheca.library.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Registration;
import org.bibliotheca.library.domain.TenantStatus;
import org.bibliotheca.library.domain.TenantType;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

/**
 * Row-level security limits every query here; each also names what it wants, so neither is the only
 * guard.
 */
@Repository
class JdbcApplications implements ApplicationStore {

  private static final String SUMMARY =
      """
      select a.id, a.tenant_id, t.type, t.name, t.country, t.status, t.created_by, a.reviewer_id,
        a.created_at, a.submitted_at, t.version
      from applications a join tenants t on t.id = a.tenant_id
      """;

  private final JdbcClient jdbc;
  private final BranchRows branches;

  JdbcApplications(JdbcClient jdbc, BranchRows branches) {
    this.jdbc = jdbc;
    this.branches = branches;
  }

  @Override
  public void lockApplicant(UUID accountId) {
    jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
        .param("applicant:" + accountId)
        .query()
        .listOfRows();
  }

  @Override
  public int undecided(UUID accountId) {
    return jdbc.sql(
            "select count(*) from tenants where created_by = ?"
                + " and status not in ('approved', 'rejected')")
        .param(accountId)
        .query(Integer.class)
        .single();
  }

  @Override
  public void create(
      UUID id, UUID tenantId, TenantType type, UUID applicantId, Registration form, Instant now) {
    jdbc.sql(
            "insert into tenants (id, type, name, country, created_by, created_at, updated_at)"
                + " values (:id, :type, :name, :country, :by, :now, :now)")
        .param("id", tenantId)
        .param("type", type.code())
        .param("name", form.name())
        .param("country", form.country())
        .param("by", applicantId)
        .param("now", utc(now))
        .update();
    jdbc.sql("insert into applications (id, tenant_id, created_at) values (?, ?, ?)")
        .param(id)
        .param(tenantId)
        .param(utc(now))
        .update();
    saveLists(id, tenantId, form);
  }

  @Override
  public Optional<Summary> lock(UUID id) {
    // The tenant's row holds the status. Locked on its own first: a joined row read before the
    // lock was granted would be out of date.
    jdbc.sql(
            "select 1 from tenants"
                + " where id = (select tenant_id from applications where id = ?) for update")
        .param(id)
        .query()
        .listOfRows();
    return summary(id);
  }

  @Override
  public Optional<Full> find(UUID id) {
    return summary(id).map(s -> new Full(s, branchesOf(s), documentsOf(id), lastDecision(id)));
  }

  @Override
  public void replace(Summary current, Registration form, Instant now) {
    jdbc.sql(
            "update tenants set name = :name, country = :country, version = version + 1,"
                + " updated_at = :now where id = :id")
        .param("name", form.name())
        .param("country", form.country())
        .param("now", utc(now))
        .param("id", current.tenantId())
        .update();
    jdbc.sql("delete from branches where tenant_id = ?").param(current.tenantId()).update();
    // Those that stay keep their row, and with it that files confirmed them.
    jdbc.sql("delete from application_documents where application_id = ? and file_id <> all (?)")
        .param(current.id())
        .param(form.documents().toArray(UUID[]::new))
        .update();
    saveLists(current.id(), current.tenantId(), form);
  }

  @Override
  public void submitted(Summary current, Instant now) {
    status(current, TenantStatus.SUBMITTED, now);
    jdbc.sql("update applications set submitted_at = ?, reviewer_id = null where id = ?")
        .param(utc(now))
        .param(current.id())
        .update();
  }

  @Override
  public void inReview(Summary current, UUID reviewerId, Instant now) {
    status(current, TenantStatus.IN_REVIEW, now);
    reviewer(current, reviewerId);
  }

  @Override
  public void decided(Summary current, Decision decision, UUID reviewerId, Instant now) {
    status(current, decision.outcome().status(), now);
    reviewer(current, reviewerId);
    jdbc.sql(
            "insert into application_decisions"
                + " (id, application_id, tenant_id, decision, reason_code, reason, decided_by,"
                + " decided_at) values (?, ?, ?, ?, ?, ?, ?, ?)")
        .param(Ids.newId())
        .param(current.id())
        .param(current.tenantId())
        .param(decision.outcome().code())
        .param(decision.reasonCode())
        .param(decision.reason())
        .param(reviewerId)
        .param(utc(now))
        .update();
  }

  @Override
  public void delete(Summary current) {
    jdbc.sql("delete from tenants where id = ?").param(current.tenantId()).update(); // cascades
  }

  @Override
  public List<Summary> ofApplicant(UUID accountId, UUID beforeOrNull, int limit) {
    return jdbc.sql(
            SUMMARY
                + " where t.created_by = :by and (:before::uuid is null or a.id < :before)"
                + " order by a.id desc limit :limit")
        .param("by", accountId)
        .param("before", beforeOrNull, Types.OTHER)
        .param("limit", limit)
        .query(JdbcApplications::read)
        .list();
  }

  @Override
  public List<Summary> queue(Set<TenantStatus> statuses, QueuePosition after, int limit) {
    return jdbc.sql(
            SUMMARY
                + " where a.submitted_at is not null and t.status in (:statuses)"
                + " and (:at::timestamptz is null or (a.submitted_at, a.id) > (:at, :id::uuid))"
                + " order by a.submitted_at, a.id limit :limit")
        .param("statuses", statuses.stream().map(TenantStatus::code).toList())
        .param("at", after == null ? null : utc(after.submittedAt()), Types.TIMESTAMP_WITH_TIMEZONE)
        .param("id", after == null ? null : after.id(), Types.OTHER)
        .param("limit", limit)
        .query(JdbcApplications::read)
        .list();
  }

  @Override
  public int deleteUnapproved(UUID accountId) {
    return jdbc.sql("delete from tenants where created_by = ? and status <> 'approved'")
        .param(accountId)
        .update();
  }

  private void saveLists(UUID id, UUID tenantId, Registration form) {
    for (BranchDetails branch : form.branches()) {
      branches.insert(Ids.newId(), tenantId, branch);
    }
    int position = 0;
    for (UUID file : form.documents()) {
      jdbc.sql(
              "insert into application_documents (application_id, tenant_id, file_id, position)"
                  + " values (?, ?, ?, ?)"
                  + " on conflict (application_id, file_id) do update"
                  + " set position = excluded.position")
          .param(id)
          .param(tenantId)
          .param(file)
          .param(position++)
          .update();
    }
  }

  private void status(Summary current, TenantStatus next, Instant now) {
    jdbc.sql("update tenants set status = ?, version = version + 1, updated_at = ? where id = ?")
        .param(next.code())
        .param(utc(now))
        .param(current.tenantId())
        .update();
  }

  private void reviewer(Summary current, UUID reviewerId) {
    jdbc.sql("update applications set reviewer_id = ? where id = ?")
        .param(reviewerId)
        .param(current.id())
        .update();
  }

  private Optional<Summary> summary(UUID id) {
    return jdbc.sql(SUMMARY + " where a.id = ?").param(id).query(JdbcApplications::read).optional();
  }

  private List<SavedBranch> branchesOf(Summary s) {
    return jdbc.sql(
            "select "
                + BranchRows.COLUMNS
                + " from branches b where b.tenant_id = ? and b.closed_at is null order by b.id")
        .param(s.tenantId())
        .query(BranchRows::read)
        .list();
  }

  private List<UUID> documentsOf(UUID id) {
    return jdbc.sql(
            "select file_id from application_documents where application_id = ? order by position")
        .param(id)
        .query(UUID.class)
        .list();
  }

  private Decided lastDecision(UUID id) {
    return jdbc.sql(
            "select decision, reason_code, reason, decided_at from application_decisions"
                + " where application_id = ? order by decided_at desc, id desc limit 1")
        .param(id)
        .query((row, n) ->
            new Decided(
                new Decision(
                    Decision.Outcome.parse(row.getString("decision")),
                    row.getString("reason_code"),
                    row.getString("reason")),
                instant(row, "decided_at")))
        .optional()
        .orElse(null);
  }

  private static Summary read(ResultSet row, int n) throws SQLException {
    return new Summary(
        row.getObject("id", UUID.class),
        row.getObject("tenant_id", UUID.class),
        TenantType.parse(row.getString("type")),
        row.getString("name"),
        row.getString("country"),
        TenantStatus.parse(row.getString("status")),
        row.getObject("created_by", UUID.class),
        row.getObject("reviewer_id", UUID.class),
        instant(row, "created_at"),
        instant(row, "submitted_at"),
        row.getInt("version"));
  }

  static Instant instant(ResultSet row, String column) throws SQLException {
    OffsetDateTime at = row.getObject(column, OffsetDateTime.class);
    return at == null ? null : at.toInstant();
  }

  static OffsetDateTime utc(Instant at) {
    return at.atOffset(ZoneOffset.UTC);
  }
}

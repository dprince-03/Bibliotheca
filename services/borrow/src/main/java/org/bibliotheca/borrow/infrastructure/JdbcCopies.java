package org.bibliotheca.borrow.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.borrow.application.CopyStore;
import org.bibliotheca.borrow.domain.Barcode;
import org.bibliotheca.borrow.domain.CopyStatus;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcCopies implements CopyStore {

  private final JdbcClient jdbc;

  JdbcCopies(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  @Override
  public List<Copy> list(UUID tenantId, Filter filter, UUID beforeOrNull, int limit) {
    return jdbc.sql(
            "select * from copies where tenant_id = :tenant and removed_at is null"
                + " and (:book::uuid is null or book_id = :book)"
                + " and (:branch::uuid is null or branch_id = :branch)"
                + " and (:status::text is null or status = :status)"
                + " and (:barcode::text is null or barcode = :barcode)"
                + " and (:before::uuid is null or id < :before)"
                + " order by id desc limit :limit")
        .param("tenant", tenantId)
        .param("book", filter.bookId(), Types.OTHER)
        .param("branch", filter.branchId(), Types.OTHER)
        .param("status", filter.status() == null ? null : filter.status().code(), Types.VARCHAR)
        .param("barcode", filter.barcode() == null ? null : filter.barcode().value(), Types.VARCHAR)
        .param("before", beforeOrNull, Types.OTHER)
        .param("limit", limit)
        .query(JdbcCopies::copy)
        .list();
  }

  @Override
  public Optional<Copy> find(UUID tenantId, UUID id) {
    return jdbc.sql("select * from copies where tenant_id = ? and id = ? and removed_at is null")
        .param(tenantId)
        .param(id)
        .query(JdbcCopies::copy)
        .optional();
  }

  @Override
  public void lockBook(UUID tenantId, UUID bookId) {
    jdbc.sql("select pg_advisory_xact_lock(hashtextextended(?, 0))")
        .param("copies:" + tenantId + ":" + bookId)
        .query((row, n) -> true)
        .single();
  }

  @Override
  public void create(UUID tenantId, UUID id, UUID bookId, UUID branchId, Barcode barcode) {
    jdbc.sql(
            "insert into copies (id, tenant_id, book_id, branch_id, barcode)"
                + " values (?, ?, ?, ?, ?)")
        .param(id)
        .param(tenantId)
        .param(bookId)
        .param(branchId)
        .param(barcode.value())
        .update();
  }

  @Override
  public boolean replace(
      UUID tenantId, UUID id, int version, UUID branchId, Barcode barcode, CopyStatus status) {
    return jdbc.sql(
                "update copies set branch_id = ?, barcode = ?, status = ?, version = version + 1,"
                    + " updated_at = now()"
                    + " where tenant_id = ? and id = ? and version = ? and removed_at is null")
            .param(branchId)
            .param(barcode.value())
            .param(status.code())
            .param(tenantId)
            .param(id)
            .param(version)
            .update()
        == 1;
  }

  @Override
  public void remove(UUID tenantId, UUID id) {
    jdbc.sql(
            "update copies set removed_at = now(), version = version + 1, updated_at = now()"
                + " where tenant_id = ? and id = ?")
        .param(tenantId)
        .param(id)
        .update();
  }

  @Override
  public int available(UUID tenantId, UUID bookId, UUID branchId) {
    return jdbc.sql(
            "select count(*) from copies where tenant_id = ? and book_id = ? and branch_id = ?"
                + " and status = 'available' and removed_at is null")
        .param(tenantId)
        .param(bookId)
        .param(branchId)
        .query(Integer.class)
        .single();
  }

  private static Copy copy(ResultSet row, int n) throws SQLException {
    return new Copy(
        row.getObject("id", UUID.class),
        row.getObject("book_id", UUID.class),
        row.getObject("branch_id", UUID.class),
        new Barcode(row.getString("barcode")),
        CopyStatus.of(row.getString("status")),
        row.getInt("version"));
  }
}

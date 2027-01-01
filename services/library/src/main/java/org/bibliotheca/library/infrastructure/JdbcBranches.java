package org.bibliotheca.library.infrastructure;

import java.sql.Types;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.application.BranchStore;
import org.bibliotheca.library.domain.BranchDetails;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcBranches implements BranchStore {

  private final JdbcClient jdbc;
  private final BranchRows rows;

  JdbcBranches(JdbcClient jdbc, BranchRows rows) {
    this.jdbc = jdbc;
    this.rows = rows;
  }

  @Override
  public void lock(UUID tenantId) {
    jdbc.sql("select 1 from tenants where id = ? for update").param(tenantId).query().listOfRows();
  }

  @Override
  public int count(UUID tenantId) {
    return jdbc.sql("select count(*) from branches where tenant_id = ? and closed_at is null")
        .param(tenantId)
        .query(Integer.class)
        .single();
  }

  @Override
  public List<SavedBranch> list(UUID tenantId, UUID afterOrNull, int limit) {
    return jdbc.sql(
            "select "
                + BranchRows.COLUMNS
                + " from branches b where b.tenant_id = :tenant and b.closed_at is null"
                + " and (:after::uuid is null or b.id > :after) order by b.id limit :limit")
        .param("tenant", tenantId)
        .param("after", afterOrNull, Types.OTHER)
        .param("limit", limit)
        .query(BranchRows::read)
        .list();
  }

  @Override
  public Optional<Versioned> find(UUID tenantId, UUID id) {
    return jdbc.sql(
            "select "
                + BranchRows.COLUMNS
                + " from branches b where b.tenant_id = ? and b.id = ? and b.closed_at is null")
        .param(tenantId)
        .param(id)
        .query((row, n) -> new Versioned(BranchRows.read(row, n), row.getInt("version")))
        .optional();
  }

  @Override
  public void create(UUID tenantId, UUID id, BranchDetails details) {
    rows.insert(id, tenantId, details);
  }

  @Override
  public boolean replace(UUID tenantId, UUID id, int version, BranchDetails details) {
    return BranchRows.bind(
                jdbc.sql(
                    "update branches set name = :name, address = :address, latitude = :latitude,"
                        + " longitude = :longitude, opening_hours = :hours::jsonb, version = version + 1,"
                        + " updated_at = now() where tenant_id = :tenant and id = :id"
                        + " and version = :version and closed_at is null"),
                details)
            .param("tenant", tenantId)
            .param("id", id)
            .param("version", version)
            .update()
        == 1;
  }

  @Override
  public void close(UUID tenantId, UUID id) {
    jdbc.sql(
            "update branches set closed_at = now(), updated_at = now(), version = version + 1"
                + " where tenant_id = ? and id = ? and closed_at is null")
        .param(tenantId)
        .param(id)
        .update();
  }
}

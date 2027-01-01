package org.bibliotheca.library.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.library.application.ApplicationStore.SavedBranch;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.library.domain.GeoPoint;
import org.bibliotheca.library.domain.OpeningHours;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.ObjectMapper;

/** Branches to and from their rows, for every store that reads them. */
@Component
class BranchRows {

  /** Needs the table as {@code b}. */
  static final String COLUMNS =
      """
      b.id, b.name, b.address, b.opening_hours, b.version,
      st_y(b.location::geometry) as latitude, st_x(b.location::geometry) as longitude\
      """;

  /** PostGIS takes longitude first. Null when there is no place yet. */
  static final String POINT =
      """
      case when cast(:longitude as float8) is null then null
      else st_setsrid(st_makepoint(:longitude, :latitude), 4326)::geography end\
      """;

  private static final ObjectMapper JSON = new ObjectMapper();
  private static final TypeReference<Map<String, List<OpeningHours.Period>>> HOURS =
      new TypeReference<>() {};

  private final JdbcClient jdbc;

  BranchRows(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  void insert(UUID id, UUID tenantId, BranchDetails branch) {
    bind(
            jdbc.sql(
                "insert into branches (id, tenant_id, name, address, location, opening_hours)"
                    + " values (:id, :tenant, :name, :address, "
                    + POINT
                    + ", :hours::jsonb)"),
            branch)
        .param("id", id)
        .param("tenant", tenantId)
        .update();
  }

  static JdbcClient.StatementSpec bind(JdbcClient.StatementSpec sql, BranchDetails branch) {
    GeoPoint at = branch.location();
    return sql.param("name", branch.name())
        .param("address", branch.address())
        .param("longitude", at == null ? null : at.longitude(), java.sql.Types.DOUBLE)
        .param("latitude", at == null ? null : at.latitude(), java.sql.Types.DOUBLE)
        .param("hours", JSON.writeValueAsString(branch.openingHours().days()));
  }

  static SavedBranch read(ResultSet row, int n) throws SQLException {
    Double latitude = row.getObject("latitude", Double.class);
    return new SavedBranch(
        row.getObject("id", UUID.class),
        new BranchDetails(
            row.getString("name"),
            row.getString("address"),
            latitude == null ? null : new GeoPoint(latitude, row.getDouble("longitude")),
            new OpeningHours(JSON.readValue(row.getString("opening_hours"), HOURS))));
  }
}

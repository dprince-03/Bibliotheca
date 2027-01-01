package org.bibliotheca.library.infrastructure;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.library.application.TenantStore;
import org.bibliotheca.library.domain.GeoBox;
import org.bibliotheca.library.domain.GeoPoint;
import org.bibliotheca.library.domain.TenantType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

@Repository
class JdbcTenants implements TenantStore {

  private final JdbcClient jdbc;

  JdbcTenants(JdbcClient jdbc) {
    this.jdbc = jdbc;
  }

  /** The numbers narrow it down with an index; PostGIS then measures the few that are left. */
  @Override
  public List<Nearby> nearby(GeoPoint place, double metres, int limit) {
    GeoBox box = GeoBox.around(place, metres);
    return jdbc.sql(
            """
            with near as (
              select distinct on (b.tenant_id) b.*, st_distance(b.location, p.at) as metres
              from branches b,
                (select st_setsrid(st_makepoint(:longitude, :latitude), 4326)::geography as at) p
              where b.closed_at is null
                and b.latitude between :south and :north
                and %s
                and st_dwithin(b.location, p.at, :metres)
              order by b.tenant_id, metres, b.id)
            select %s, b.metres, t.id as tenant, t.type, t.name as tenant_name, t.country
            from near b join tenants t on t.id = b.tenant_id
            where t.status = 'approved' and t.type = 'library'
            order by b.metres, t.id limit :limit\
            """
                .formatted(
                    box.crossesDateLine()
                        ? "(b.longitude >= :west or b.longitude <= :east)"
                        : "b.longitude between :west and :east",
                    BranchRows.COLUMNS))
        .param("longitude", place.longitude())
        .param("latitude", place.latitude())
        .param("south", box.south())
        .param("north", box.north())
        .param("west", box.west())
        .param("east", box.east())
        .param("metres", metres)
        .param("limit", limit)
        .query((row, n) ->
            new Nearby(
                tenant(row, "tenant", "tenant_name"),
                BranchRows.read(row, n),
                row.getDouble("metres")))
        .list();
  }

  @Override
  public Optional<Tenant> find(UUID id) {
    return jdbc.sql(
            "select id, type, name, country from tenants where id = ? and status = 'approved'")
        .param(id)
        .query((row, n) -> tenant(row, "id", "name"))
        .optional();
  }

  private static Tenant tenant(ResultSet row, String id, String name) throws SQLException {
    return new Tenant(
        row.getObject(id, UUID.class),
        TenantType.parse(row.getString("type")),
        row.getString(name),
        row.getString("country"));
  }
}

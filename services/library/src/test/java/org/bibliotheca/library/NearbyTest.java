package org.bibliotheca.library;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.support.TransactionTemplate;

/** Finding libraries near a place. Each test uses its own part of the world. */
class NearbyTest extends IntegrationTest {

  @Autowired JdbcTemplate jdbc;
  @Autowired TransactionTemplate transactions;

  private List<String> names(String query) {
    Answer answer = call("GET", "/v1/tenants?" + query, null, null);
    assertThat(answer.status()).isEqualTo(200);
    List<String> names = new ArrayList<>();
    answer.body().path("items").forEach(i -> names.add(i.path("name").asString()));
    return names;
  }

  @Test
  void approvedLibrariesNearestFirstWithoutAToken() {
    approved("library", "Far", branch("Far", 50.20, 10.0));
    approved("library", "Two", branch("Away", 50.15, 10.0), branch("Close", 50.01, 10.0));
    approved("library", "Near", branch("Near", 50.05, 10.0));
    approved("school", "School", branch("School", 50.0, 10.0));
    submitted(Person.reader(), "library", "Waiting", branch("Waiting", 50.0, 10.0));

    assertThat(names("latitude=50&longitude=10")).containsExactly("Two", "Near", "Far");
    assertThat(names("latitude=50&longitude=10&radius_km=10")).containsExactly("Two", "Near");
    assertThat(names("latitude=50&longitude=10&limit=1")).containsExactly("Two");
    var first =
        call("GET", "/v1/tenants?latitude=50.00&longitude=10", null, null)
            .body()
            .path("items")
            .get(0);
    assertThat(first.path("nearest_branch").path("name").asString()).isEqualTo("Close");
    assertThat(first.path("distance_metres").asInt()).isBetween(1100, 1125);
  }

  @Test
  void itWorksAcrossTheDateLine() {
    approved("library", "East", branch("East", -17.0, 179.95));
    assertThat(names("latitude=-17&longitude=-179.95")).containsExactly("East");
  }

  @Test
  void itWorksNextToThePole() {
    approved("library", "Pole", branch("Pole", 89.9, -170.0));
    assertThat(names("latitude=89.9&longitude=10")).containsExactly("Pole");
  }

  @Test
  void anExactPositionIsRefused() {
    Answer answer = call("GET", "/v1/tenants?latitude=50.123&longitude=10", null, null);
    assertThat(answer.text("code")).isEqualTo("LOCATION_TOO_PRECISE");
    assertThat(answer.raw().body()).doesNotContain("50.123");
    for (String bad :
        List.of(
            "latitude=91&longitude=0",
            "latitude=NaN&longitude=0",
            "latitude=1e999999999&longitude=0",
            "latitude=1",
            "latitude=1&longitude=1&radius_km=101",
            "latitude=1&longitude=1&limit=101")) {
      assertThat(call("GET", "/v1/tenants?" + bad, null, null).status()).as(bad).isEqualTo(400);
    }
  }

  @Test
  void aPageIsPublicForALibraryAndPrivateForASchool() {
    UUID library = approved("library", "Page", branch("A", 40.0, 10.0), branch("B", 40.0, 10.0));
    Answer page = call("GET", "/v1/tenants/" + library, null, null);
    assertThat(page.status()).isEqualTo(200);
    assertThat(page.body().path("branches")).hasSize(2);

    UUID school = approved("school", "Hidden", branch("A", 40.0, 10.0));
    String path = "/v1/tenants/" + school;
    assertThat(call("GET", path, null, null).status()).isEqualTo(404);
    assertThat(call("GET", path, Person.staff(library, "library_owner"), null).status())
        .isEqualTo(404);
    Answer own = call("GET", path, Person.staff(school, "teacher"), null);
    assertThat(own.text("name")).isEqualTo("Hidden");
    assertThat(own.body().path("branches")).hasSize(1);
    assertThat(call("DELETE", path, Person.staff(school, "school_admin"), null).status())
        .isIn(403, 405);
  }

  /** Anyone can ask without signing in, so it must stay cheap with 20,000 libraries. */
  @Test
  void itStaysQuickWithManyLibraries() {
    transactions.executeWithoutResult(s -> {
      jdbc.execute("select set_config('app.scope', 'review', true)");
      jdbc.execute(
          "insert into tenants (id, type, name, country, status, created_by) select"
              + " md5('t' || i)::uuid, 'library', 'Many ' || i, 'NG', 'approved', md5('owner')::uuid"
              + " from generate_series(1, 20000) i");
    });
    transactions.executeWithoutResult(s -> {
      // As each tenant in turn would be slow, and no service path inserts like this.
      jdbc.execute("select set_config('app.account_id', md5('owner')::uuid::text, true)");
      jdbc.execute("update tenants set status = 'draft' where created_by = md5('owner')::uuid");
      jdbc.execute(
          "insert into branches (id, tenant_id, name, address, latitude, longitude) select"
              + " md5('b' || i)::uuid, md5('t' || i)::uuid, 'B', 'A',"
              + " -30 + random() * 10, -60 + random() * 10"
              + " from generate_series(1, 20000) i");
      jdbc.execute("update tenants set status = 'approved' where created_by = md5('owner')::uuid");
    });
    String query = "latitude=-25&longitude=-55&radius_km=100";
    names(query); // warm
    long start = System.nanoTime();
    assertThat(names(query)).hasSize(50);
    long ms = (System.nanoTime() - start) / 1_000_000;
    assertThat(ms).isLessThan(500);
  }
}

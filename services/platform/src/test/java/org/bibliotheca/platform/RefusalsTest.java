package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;

import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** What a service refuses, and to whom. */
class RefusalsTest extends IntegrationTest {

  private static String person(Object tenant, String... roles) throws Exception {
    Map<String, Object> claims =
        new java.util.HashMap<>(
            Map.of("sub", Ids.newId().toString(), "aud", "test-audience", "roles", List.of(roles)));
    if (tenant != null) {
      claims.put("tenant_id", tenant.toString());
    }
    return token(claims);
  }

  @ParameterizedTest
  @CsvSource({
    "FORBIDDEN, 403",
    "NOT_FOUND, 404",
    "CONFLICT, 409",
    "STALE, 412",
    "RULE, 422",
    "TOO_MANY, 429",
    "UNAVAILABLE, 503"
  })
  void eachKindHasItsStatus(String kind, int status) throws Exception {
    HttpResponse<String> r = get("/v1/refused?kind=" + kind, person(null));
    assertThat(r.statusCode()).isEqualTo(status);
    assertThat(r.body()).contains("\"code\":\"BECAUSE\"").contains("Because.");
    assertThat(r.headers().firstValue("Content-Type")).hasValue("application/problem+json");
  }

  @Test
  void aRoleCountsOnlyInAnOrganisation() throws Exception {
    Object tenant = Ids.newId();
    assertThat(get("/v1/desk", person(tenant, "librarian")).body()).contains(tenant.toString());
    assertThat(get("/v1/desk", person(tenant, "teacher")).statusCode()).isEqualTo(403);
    assertThat(get("/v1/desk", person(tenant)).statusCode()).isEqualTo(403);
    assertThat(get("/v1/desk", person(null, "librarian")).statusCode()).isEqualTo(403);
  }

  @Test
  void aPublicPathStillAsksWhoItIs() throws Exception {
    assertThat(get("/public/mine", null).statusCode()).isEqualTo(401);
    assertThat(get("/public/mine", person(null)).statusCode()).isEqualTo(200);
  }
}

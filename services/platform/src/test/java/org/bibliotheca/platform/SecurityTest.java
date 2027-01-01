package org.bibliotheca.platform;

import static org.assertj.core.api.Assertions.assertThat;

import com.jayway.jsonpath.JsonPath;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import java.net.http.HttpResponse;
import java.util.List;
import java.util.Map;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.Test;

/** Deny by default, and the caller comes from the verified token only. */
class SecurityTest extends IntegrationTest {

  private final String account = Ids.newId().toString();
  private final String tenant = Ids.newId().toString();

  @Test
  void healthNeedsNoToken() throws Exception {
    assertThat(get("/healthz", null).statusCode()).isEqualTo(200);
    assertThat(get("/readyz", null).statusCode()).isEqualTo(200);
  }

  @Test
  void publicPathsNeedNoToken() throws Exception {
    assertThat(get("/public/ping", null).statusCode()).isEqualTo(200);
  }

  @Test
  void everythingElseNeedsAToken() throws Exception {
    HttpResponse<String> response = get("/v1/whoami", null);
    assertUnauthenticated(response, "/v1/whoami");
    assertThat(response.headers().firstValue("WWW-Authenticate")).hasValue("Bearer");
  }

  @Test
  void aValidTokenSetsTheCaller() throws Exception {
    HttpResponse<String> response =
        get(
            "/v1/whoami",
            token(Map.of("sub", account, "tenant_id", tenant, "aud", "test-audience")));
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat((String) JsonPath.read(response.body(), "$.account")).isEqualTo(account);
    assertThat((String) JsonPath.read(response.body(), "$.tenant")).isEqualTo(tenant);
  }

  @Test
  void aReaderTokenHasNoTenant() throws Exception {
    HttpResponse<String> response =
        get("/v1/whoami", token(Map.of("sub", account, "aud", "test-audience")));
    assertThat(response.statusCode()).isEqualTo(200);
    assertThat((String) JsonPath.read(response.body(), "$.tenant")).isEmpty();
  }

  @Test
  void gatewayHeadersAreNotTrusted() throws Exception {
    HttpResponse<String> response =
        send("/v1/whoami", Map.of("x-account-id", account, "x-tenant-id", tenant));
    assertUnauthenticated(response, "/v1/whoami");
  }

  @Test
  void refusesBadTokens() throws Exception {
    RSAKey otherKey = new RSAKeyGenerator(2048).keyID("test").generate();
    Map<String, String> bad =
        Map.of(
            "wrong audience", token(Map.of("sub", account, "aud", "other-service")),
            "no audience", token(Map.of("sub", account)),
            "sub is not a UUID",
                token(Map.of("sub", "someone@example.com", "aud", "test-audience")),
            "tenant is not a UUID",
                token(Map.of("sub", account, "tenant_id", "library-1", "aud", "test-audience")),
            "wrong key", token(otherKey, Map.of("sub", account, "aud", "test-audience")),
            "not a token", "not-a-token");
    for (Map.Entry<String, String> entry : bad.entrySet()) {
      HttpResponse<String> response = get("/v1/whoami", entry.getValue());
      assertThat(response.statusCode()).as(entry.getKey()).isEqualTo(401);
    }
  }

  @Test
  void acceptsAnAudienceList() throws Exception {
    String token = token(Map.of("sub", account, "aud", List.of("other-service", "test-audience")));
    assertThat(get("/v1/whoami", token).statusCode()).isEqualTo(200);
  }

  @Test
  void internalPathsTakeAServiceTokenFromAListedCaller() throws Exception {
    String token = token(Map.of("sub", "auth", "aud", "platform-test"));
    assertThat(postJson("/v1/internal/work", "{}", token).statusCode()).isEqualTo(200);
  }

  @Test
  void internalPathsRefuseEveryoneElse() throws Exception {
    Map<String, String> bad =
        Map.of(
            "a person's token", token(Map.of("sub", account, "aud", "test-audience")),
            "a service not on the list", token(Map.of("sub", "chat", "aud", "platform-test")),
            "a token for another service", token(Map.of("sub", "auth", "aud", "email")));
    for (Map.Entry<String, String> entry : bad.entrySet()) {
      assertThat(postJson("/v1/internal/work", "{}", entry.getValue()).statusCode())
          .as(entry.getKey())
          .isEqualTo(401);
    }
    assertThat(postJson("/v1/internal/work", "{}", null).statusCode()).isEqualTo(401);
  }

  @Test
  void aServiceTokenOpensNothingElse() throws Exception {
    String token = token(Map.of("sub", "auth", "aud", "platform-test"));
    assertThat(get("/v1/whoami", token).statusCode()).isEqualTo(401);
  }

  private HttpResponse<String> send(String path, Map<String, String> headers) throws Exception {
    var request =
        java.net.http.HttpRequest.newBuilder(
            java.net.URI.create("http://localhost:" + port + path));
    headers.forEach(request::header);
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  static void assertUnauthenticated(HttpResponse<String> response, String path) {
    assertThat(response.statusCode()).isEqualTo(401);
    assertThat(response.headers().firstValue("Content-Type")).hasValue("application/problem+json");
    assertThat((String) JsonPath.read(response.body(), "$.code")).isEqualTo("UNAUTHENTICATED");
    assertThat((String) JsonPath.read(response.body(), "$.instance")).isEqualTo(path);
    assertThat((Integer) JsonPath.read(response.body(), "$.status")).isEqualTo(401);
  }
}

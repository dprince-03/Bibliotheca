package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.auth.application.Credentials;
import org.bibliotheca.auth.application.ServiceClients;
import org.bibliotheca.auth.application.TokenIssuer;
import org.bibliotheca.auth.domain.EmailAddress;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** Tokens for other services, and the address notification asks for (ADR 0023, ADR 0024). */
class ServiceTokensTest extends IntegrationTest {

  private static final String SECRET = "test-only-notification-secret";
  private static final String LIBRARY_SECRET = "test-only-library-secret";
  private static final String FILES_SECRET = "test-only-files-secret";

  @Autowired TokenIssuer tokens;
  @Autowired Credentials credentials;

  private final UUID account = UUID.randomUUID();
  private final String email = "reader-" + account + "@example.com";

  @Test
  void theRightSecretGetsAOneMinuteTokenForOneService() throws Exception {
    HttpResponse<String> response = ask("notification", SECRET, "auth");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
    JsonNode body = new ObjectMapper().readTree(response.body());
    assertThat(body.get("expires_in").asInt()).isEqualTo(60);
    JWTClaimsSet claims = SignedJWT.parse(body.get("access_token").asString()).getJWTClaimsSet();
    assertThat(claims.getSubject()).isEqualTo("notification");
    assertThat(claims.getAudience()).containsExactly("auth");
  }

  @Test
  void theNextSecretWorksBesideTheOldOne() throws Exception {
    assertThat(ask("notification", "test-only-next-secret", "auth").statusCode()).isEqualTo(200);
  }

  @Test
  void aWrongSecretAndAnUnknownServiceLookTheSame() throws Exception {
    HttpResponse<String> wrong = ask("notification", "wrong", "auth");
    HttpResponse<String> unknown = ask("nobody", SECRET, "auth");

    assertThat(wrong.statusCode()).isEqualTo(401);
    assertThat(wrong.body()).contains("SERVICE_SECRET_INVALID");
    assertThat(unknown.statusCode()).isEqualTo(401);
    assertThat(unknown.body()).contains("SERVICE_SECRET_INVALID");
    assertThat(ask(null, null, "auth").statusCode()).isEqualTo(401);
  }

  @Test
  void aServiceMayCallOnlyTheServicesOnItsList() throws Exception {
    HttpResponse<String> response = ask("notification", SECRET, "payments");

    assertThat(response.statusCode()).isEqualTo(403);
    assertThat(response.body()).contains("AUDIENCE_NOT_ALLOWED");
  }

  /** ADR 0024: each service may reach only the ones it needs. */
  @Test
  void libraryAndFilesMayCallOnlyWhatTheyNeed() throws Exception {
    assertThat(ask("library", LIBRARY_SECRET, "files").statusCode()).isEqualTo(200);
    assertThat(ask("library", LIBRARY_SECRET, "notification").statusCode()).isEqualTo(200);
    assertThat(ask("library", LIBRARY_SECRET, "auth").statusCode()).isEqualTo(403);
    assertThat(ask("files", FILES_SECRET, "library").statusCode()).isEqualTo(200);
    assertThat(ask("files", FILES_SECRET, "auth").statusCode()).isEqualTo(403);
    assertThat(ask("files", LIBRARY_SECRET, "library").statusCode()).isEqualTo(401);
  }

  @Test
  void notificationReadsAnAddress() throws Exception {
    credentials.add(account, EmailAddress.parse(email).orElseThrow(), "$argon2id$not-a-real-hash");
    String token =
        new ObjectMapper()
            .readTree(ask("notification", SECRET, "auth").body())
            .get("access_token")
            .asString();

    HttpResponse<String> response = address(account, token);

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.headers().firstValue("Cache-Control")).hasValue("no-store");
    JsonNode body = new ObjectMapper().readTree(response.body());
    assertThat(body.get("email").asString()).isEqualTo(email);
    assertThat(body.get("verified").asBoolean()).isFalse();
    assertThat(address(UUID.randomUUID(), token).statusCode()).isEqualTo(404);
  }

  @Test
  void nobodyElseReadsAnAddress() throws Exception {
    credentials.add(account, EmailAddress.parse(email).orElseThrow(), "$argon2id$not-a-real-hash");
    String person = tokens.issue(account, UUID.randomUUID(), true, true, null, List.of());

    assertThat(address(account, null).statusCode()).isEqualTo(401);
    assertThat(address(account, person).statusCode()).as("their own token").isEqualTo(401);
    assertThat(address(account, tokens.issueForService("files", "auth")).statusCode())
        .as("a service not on the list")
        .isEqualTo(401);
    assertThat(address(account, tokens.issueForService("notification", "email")).statusCode())
        .as("a token for another service")
        .isEqualTo(401);
  }

  @Test
  void aServiceWithNoSecretGetsNothingAndABadHashStopsTheStart() {
    ServiceClients clients = new ServiceClients(tokens).add("files", List.of(""), Set.of("auth"));

    assertThatThrownBy(() -> clients.token("files", "", "auth"))
        .isInstanceOf(ServiceClients.Refused.class);
    assertThatThrownBy(() -> clients.add("files", List.of("the-secret-itself"), Set.of()))
        .isInstanceOf(IllegalArgumentException.class)
        .hasMessageNotContaining("the-secret-itself");
  }

  private HttpResponse<String> ask(String name, String secret, String audience) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(uri("/v1/internal/service-tokens"))
            .header("Content-Type", "application/json")
            .POST(HttpRequest.BodyPublishers.ofString("{\"audience\":\"" + audience + "\"}"));
    if (name != null) {
      request.header(
          "Authorization",
          "Basic "
              + Base64.getEncoder()
                  .encodeToString((name + ":" + secret).getBytes(StandardCharsets.UTF_8)));
    }
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  private HttpResponse<String> address(UUID id, String token) throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(uri("/v1/internal/accounts/" + id + "/email-address"));
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  private URI uri(String path) {
    return URI.create("http://localhost:" + port + path);
  }
}

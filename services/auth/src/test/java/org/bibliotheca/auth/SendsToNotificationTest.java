package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.nimbusds.jose.crypto.RSASSAVerifier;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.UUID;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.Test;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.context.TestPropertySource;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** With the dev mailbox off, as in every shared environment, sign-up reaches notification. */
@TestPropertySource(properties = "bibliotheca.auth.dev-mailbox=false")
class SendsToNotificationTest extends IntegrationTest {

  record Received(String path, String authorization, String body) {}

  static final BlockingQueue<Received> RECEIVED = new LinkedBlockingQueue<>();
  static final HttpServer NOTIFICATION;

  static {
    try {
      NOTIFICATION = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    } catch (java.io.IOException e) {
      throw new ExceptionInInitializerError(e);
    }
    NOTIFICATION.createContext(
        "/",
        exchange -> {
          RECEIVED.add(
              new Received(
                  exchange.getRequestURI().getPath(),
                  exchange.getRequestHeaders().getFirst("Authorization"),
                  new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8)));
          exchange.sendResponseHeaders(202, -1);
          exchange.close();
        });
    NOTIFICATION.start();
  }

  @DynamicPropertySource
  static void notification(DynamicPropertyRegistry registry) {
    registry.add(
        "NOTIFICATION_URL", () -> "http://127.0.0.1:" + NOTIFICATION.getAddress().getPort());
  }

  @AfterAll
  static void stop() {
    NOTIFICATION.stop(0);
  }

  @Test
  void signUpSendsTheLinkWithATokenOnlyNotificationAccepts() throws Exception {
    String email = "reader-" + UUID.randomUUID() + "@example.com";
    HttpRequest signUp =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + "/v1/accounts"))
            .header("Content-Type", "application/json")
            .POST(
                HttpRequest.BodyPublishers.ofString(
                    "{\"email\":\"" + email + "\",\"password\":\"correct horse battery staple\"}"))
            .build();
    assertThat(http.send(signUp, HttpResponse.BodyHandlers.discarding()).statusCode())
        .isEqualTo(202);

    Received call = RECEIVED.poll(15, TimeUnit.SECONDS);
    assertThat(call).isNotNull();
    assertThat(call.path()).isEqualTo("/v1/internal/account-messages");
    JsonNode body = new ObjectMapper().readTree(call.body());
    assertThat(body.get("type").asString()).isEqualTo("verify_email");
    assertThat(body.get("email").asString()).isEqualTo(email);
    assertThat(body.get("link").asString()).startsWith("https://app.test/verify-email#token=");

    SignedJWT token = SignedJWT.parse(call.authorization().substring("Bearer ".length()));
    JWKSet keys = JWKSet.parse(get("/v1/jwks").body());
    assertThat(
            token.verify(
                new RSASSAVerifier(keys.getKeyByKeyId(token.getHeader().getKeyID()).toRSAKey())))
        .isTrue();
    JWTClaimsSet claims = token.getJWTClaimsSet();
    assertThat(claims.getSubject()).isEqualTo("auth");
    assertThat(claims.getAudience()).containsExactly("notification");
    assertThat(claims.getIssuer()).isEqualTo("https://auth.test");
    assertThat(claims.getExpirationTime().getTime() - claims.getIssueTime().getTime())
        .isEqualTo(60_000);
  }
}

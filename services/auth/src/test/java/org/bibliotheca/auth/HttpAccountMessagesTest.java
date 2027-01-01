package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import com.sun.net.httpserver.HttpServer;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.infrastructure.HttpAccountMessages;
import org.bibliotheca.platform.ids.Ids;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/** The call to notification's internal API, against a small HTTP server. */
class HttpAccountMessagesTest {

  record Received(String path, String authorization, String body) {}

  private final List<Received> received = new CopyOnWriteArrayList<>();
  private final CountDownLatch release = new CountDownLatch(1);
  private final SimpleMeterRegistry meters = new SimpleMeterRegistry();
  private final UUID account = Ids.newId();
  private final EmailAddress to = EmailAddress.parse("ada@example.com").orElseThrow();
  private volatile int status = 202;
  private HttpServer server;
  private HttpAccountMessages messages;

  @BeforeEach
  void start() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          String body =
              new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
          try {
            release.await();
          } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
          }
          received.add(
              new Received(
                  exchange.getRequestURI().getPath(),
                  exchange.getRequestHeaders().getFirst("Authorization"),
                  body));
          exchange.sendResponseHeaders(status, -1);
          exchange.close();
        });
    server.start();
    messages =
        new HttpAccountMessages(
            HttpClient.newHttpClient(),
            URI.create("http://127.0.0.1:" + server.getAddress().getPort()),
            Duration.ofSeconds(5),
            () -> "service-token",
            meters);
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  @Test
  void sendsTheLinkWithAServiceTokenWithoutMakingTheCallerWait() {
    messages.resetPassword(account, to, "https://app.test/reset?token=abc");
    assertThat(received).as("the server has not answered yet").isEmpty();
    release.countDown();
    messages.close(); // waits for the call

    assertThat(received).hasSize(1);
    assertThat(received.getFirst().path()).isEqualTo("/v1/internal/account-messages");
    assertThat(received.getFirst().authorization()).isEqualTo("Bearer service-token");
    JsonNode body = new ObjectMapper().readTree(received.getFirst().body());
    assertThat(body.get("account_id").asString()).isEqualTo(account.toString());
    assertThat(body.get("type").asString()).isEqualTo("reset_password");
    assertThat(body.get("email").asString()).isEqualTo("ada@example.com");
    assertThat(body.get("link").asString()).isEqualTo("https://app.test/reset?token=abc");
    assertThat(failures()).isZero();
  }

  @Test
  void leavesTheLinkOutWhenThereIsNone() {
    release.countDown();
    messages.passwordChanged(account, to);
    messages.close();

    assertThat(new ObjectMapper().readTree(received.getFirst().body()).has("link")).isFalse();
  }

  @Test
  void countsARefusalAndDoesNotThrow() {
    status = 503;
    release.countDown();
    messages.signInLocked(account, to);
    messages.close();

    assertThat(failures()).isEqualTo(1);
  }

  private double failures() {
    return meters.get("auth.account_messages.failed").counter().count();
  }
}

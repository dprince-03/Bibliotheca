package org.bibliotheca.platform.calls;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;
import org.bibliotheca.platform.calls.ServiceCalls.NoAnswer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class ServiceCallsTest {

  private final List<String> asked = new CopyOnWriteArrayList<>();
  private HttpServer server;
  private URI url;
  private int expiresIn = 60;
  private int status = 200;
  private String answer = "{\"ok\": true}";

  @BeforeEach
  void start() throws Exception {
    server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
    server.createContext(
        "/",
        exchange -> {
          String body =
              new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
          String path = exchange.getRequestURI().getPath();
          asked.add(
              path + " " + exchange.getRequestHeaders().getFirst("Authorization") + " " + body);
          boolean token = path.endsWith("/service-tokens");
          byte[] out =
              (token ? "{\"access_token\": \"t\", \"expires_in\": " + expiresIn + "}" : answer)
                  .getBytes(StandardCharsets.UTF_8);
          exchange.sendResponseHeaders(token ? 200 : status, out.length);
          exchange.getResponseBody().write(out);
          exchange.close();
        });
    server.start();
    url = URI.create("http://127.0.0.1:" + server.getAddress().getPort());
  }

  @AfterEach
  void stop() {
    server.stop(0);
  }

  private ServiceCalls calls(String secret) {
    return new ServiceCalls(
        HttpClient.newHttpClient(), url, "borrow", secret, Duration.ofMillis(500));
  }

  private long tokens() {
    return asked.stream().filter(a -> a.contains("service-tokens")).count();
  }

  @Test
  void aTokenIsAskedForOnceAndUsed() {
    ServiceCalls calls = calls("s");
    for (int i = 0; i < 3; i++) {
      assertThat(
              calls
                  .call("books", "POST", url.resolve("/v1/internal/x"), Map.of("book_id", "1"))
                  .json()
                  .path("ok")
                  .asBoolean())
          .isTrue();
    }
    assertThat(tokens()).isEqualTo(1);
    assertThat(asked.getFirst()).contains("Basic Ym9ycm93OnM=", "\"audience\":\"books\"");
    assertThat(asked.getLast()).isEqualTo("/v1/internal/x Bearer t {\"book_id\":\"1\"}");
    calls.call("library", "GET", url.resolve("/v1/internal/x"), null);
    assertThat(tokens()).as("each service has its own").isEqualTo(2);
  }

  @Test
  void aRefusedOrOldTokenIsReplaced() {
    ServiceCalls calls = calls("s");
    status = 401;
    assertThatThrownBy(() -> calls.call("books", "GET", url.resolve("/x"), null))
        .isInstanceOf(NoAnswer.class);
    status = 404;
    expiresIn = 0;
    assertThat(calls.call("books", "GET", url.resolve("/x"), null).status()).isEqualTo(404);
    calls.call("books", "GET", url.resolve("/x"), null);
    assertThat(tokens()).isEqualTo(3);
  }

  @Test
  void everyFailureIsNoAnswerAndSaysNothingSecret() {
    assertThatThrownBy(() -> calls("").call("books", "GET", url, null))
        .isInstanceOf(NoAnswer.class);
    answer = "<html>";
    assertThatThrownBy(() -> calls("s").call("books", "GET", url.resolve("/x"), null).json())
        .isInstanceOf(NoAnswer.class);
    server.stop(0);
    assertThatThrownBy(() -> calls("top-secret").call("books", "GET", url, null))
        .isInstanceOf(NoAnswer.class)
        .hasMessageNotContaining("top-secret");
  }
}

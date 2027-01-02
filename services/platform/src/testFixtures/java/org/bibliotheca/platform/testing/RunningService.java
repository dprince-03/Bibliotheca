package org.bibliotheca.platform.testing;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Clock;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.function.IntFunction;
import java.util.stream.IntStream;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import tools.jackson.databind.ObjectMapper;

/**
 * The running service with a real Kafka and {@link OtherServices}. Started once for every test
 * class, so Spring reuses one context. {@link ServiceTest} adds PostgreSQL.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
@Import(RunningService.Clocks.class)
public abstract class RunningService {

  protected static final TestClock CLOCK = new TestClock();
  private static final HttpClient HTTP = HttpClient.newHttpClient();
  private static final ObjectMapper JSON = new ObjectMapper();

  @DynamicPropertySource
  static void surroundings(DynamicPropertyRegistry registry) {
    registry.add("spring.kafka.bootstrap-servers", Topics::servers);
    registry.add("bibliotheca.security.jwk-set-uri", () -> OtherServices.url() + "/v1/jwks");
    registry.add("bibliotheca.security.audience", () -> "test-audience");
    registry.add("bibliotheca.service-calls.auth-url", OtherServices::url);
    registry.add("bibliotheca.service-calls.secret", () -> "test-secret");
  }

  @TestConfiguration(proxyBeanMethods = false)
  public static class Clocks {
    @Bean
    @Primary
    Clock testClock() {
      return CLOCK;
    }
  }

  @LocalServerPort protected int port;

  /**
   * @param person null for nobody
   * @param body JSON, or null for none
   * @param headers names and values in turn
   */
  protected Answer call(String method, String path, Person person, String body, String... headers) {
    return send(method, path, person == null ? null : OtherServices.token(person), body, headers);
  }

  protected Answer get(String path, Person person) {
    return call("GET", path, person, null);
  }

  protected Answer post(String path, Person person, String body, String... headers) {
    return call("POST", path, person, body, headers);
  }

  /** As another service. */
  protected Answer callAs(String from, String to, String method, String path, String body) {
    return send(method, path, OtherServices.serviceToken(from, to), body);
  }

  private Answer send(String method, String path, String token, String body, String... headers) {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    if (headers.length > 0) {
      request.headers(headers);
    }
    try {
      HttpResponse<String> r = HTTP.send(request.build(), HttpResponse.BodyHandlers.ofString());
      boolean json = r.headers().firstValue("Content-Type").orElse("").contains("json");
      return new Answer(
          r.statusCode(), JSON.readTree(json && !r.body().isEmpty() ? r.body() : "{}"), r);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** The same thing, this many times at once. */
  protected static <T> List<T> atOnce(int times, IntFunction<T> work) {
    try (var threads = Executors.newVirtualThreadPerTaskExecutor()) {
      return IntStream.range(0, times)
          .mapToObj(i -> CompletableFuture.supplyAsync(() -> work.apply(i), threads))
          .toList()
          .stream()
          .map(CompletableFuture::join)
          .toList();
    }
  }
}

package org.bibliotheca.books;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.ZoneOffset;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Primary;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The running service with real PostgreSQL and Kafka, and a key set served the way auth serves it.
 * Started once for every test class, so Spring reuses one context.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTest {

  static final PostgreSQLContainer POSTGRES =
      new PostgreSQLContainer("postgres:18-alpine").withInitScript("init-app-role.sql");
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  static final RSAKey KEY;
  static final HttpServer JWKS;
  static final TestClock CLOCK = new TestClock();

  /** What Open Library knows, by ISBN; anything else is unknown to it. */
  static final Map<String, String> OPEN_LIBRARY = new ConcurrentHashMap<>();

  static volatile int openLibraryStatus = 200;

  static {
    POSTGRES.start();
    KAFKA.start();
    try {
      KEY = new RSAKeyGenerator(2048).keyID("test").generate();
      byte[] jwks = new JWKSet(KEY.toPublicJWK()).toString().getBytes(StandardCharsets.UTF_8);
      JWKS = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
      JWKS.createContext(
          "/v1/jwks",
          exchange -> {
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(200, jwks.length);
            exchange.getResponseBody().write(jwks);
            exchange.close();
          });
      JWKS.createContext(
          "/api/books",
          exchange -> {
            String query = exchange.getRequestURI().getQuery();
            String key = query.substring("bibkeys=".length(), query.indexOf('&'));
            String known = OPEN_LIBRARY.get(key.substring("ISBN:".length()));
            byte[] answer =
                (known == null ? "{}" : "{\"" + key + "\": {\"details\": " + known + "}}")
                    .getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(openLibraryStatus, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
          });
      JWKS.start();
    } catch (Exception e) {
      throw new ExceptionInInitializerError(e);
    }
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "app_user");
    registry.add("spring.datasource.password", () -> "app_password");
    registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    registry.add(
        "bibliotheca.security.jwk-set-uri",
        () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/v1/jwks");
  }

  @DynamicPropertySource
  static void openLibrary(DynamicPropertyRegistry registry) {
    registry.add(
        "bibliotheca.books.open-library-url",
        () -> "http://127.0.0.1:" + JWKS.getAddress().getPort());
  }

  @TestConfiguration(proxyBeanMethods = false)
  static class Clocks {
    @Bean
    @Primary
    Clock testClock() {
      return CLOCK;
    }
  }

  @LocalServerPort int port;

  final HttpClient http = HttpClient.newHttpClient();

  /** Who a request is from, as auth's tokens say it. */
  record Person(UUID account, UUID tenant, List<String> roles, boolean emailVerified) {

    static Person reader() {
      return new Person(Ids.newId(), null, List.of(), true);
    }

    static Person staff(UUID tenant, String role) {
      return new Person(Ids.newId(), tenant, List.of(role), true);
    }
  }

  /** What auth gives a service that calls this one. */
  static String serviceToken(String service, String audience) {
    return sign(
        new JWTClaimsSet.Builder()
            .subject(service)
            .audience(audience)
            .expirationTime(new Date(System.currentTimeMillis() + 60_000))
            .build());
  }

  static String token(Person person) {
    return sign(
        new JWTClaimsSet.Builder()
            .subject(person.account().toString())
            .audience("test-audience")
            .expirationTime(new Date(System.currentTimeMillis() + 600_000))
            .claim("roles", person.roles())
            .claim("tenant_id", person.tenant() == null ? null : person.tenant().toString())
            .claim("email_verified", person.emailVerified())
            .build());
  }

  private static String sign(JWTClaimsSet claims) {
    try {
      SignedJWT jwt =
          new SignedJWT(
              new JWSHeader.Builder(JWSAlgorithm.RS256)
                  .keyID("test")
                  .type(JOSEObjectType.JWT)
                  .build(),
              claims);
      jwt.sign(new RSASSASigner(KEY));
      return jwt.serialize();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** An answer, with its body read as JSON. */
  record Answer(int status, JsonNode body, HttpResponse<String> raw) {

    String text(String field) {
      return body.path(field).asString(null);
    }

    String etag() {
      return raw.headers().firstValue("ETag").orElseThrow();
    }
  }

  private static final ObjectMapper JSON = new ObjectMapper();

  Answer call(String method, String path, Person person, String body, String... headers) {
    return send(method, path, person == null ? null : token(person), body, headers);
  }

  /** As another service. */
  Answer callAs(String service, String method, String path, String body) {
    return send(method, path, serviceToken(service, "books"), body);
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
      HttpResponse<String> r = http.send(request.build(), HttpResponse.BodyHandlers.ofString());
      boolean json = r.headers().firstValue("Content-Type").orElse("").contains("json");
      return new Answer(r.statusCode(), json ? JSON.readTree(r.body()) : null, r);
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** A form with everything readers need. */
  static String form(String title, String isbn) {
    return """
    {"title": "%s", "language": "en", "age_rating": 12, "subjects": ["Fiction"],
     "contributors": [{"name": "Ada Writer", "role": "author"}],
     "formats": [{"format": "print", "isbn": %s}]}\
    """
        .formatted(title, isbn == null ? "null" : "\"" + isbn + "\"");
  }

  /** An ISBN nobody used yet. */
  static String isbn() {
    String twelve = "978%09d".formatted(NEXT_ISBN.incrementAndGet());
    int sum = 0;
    for (int i = 0; i < 12; i++) {
      sum += (twelve.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
    }
    return twelve + (10 - sum % 10) % 10;
  }

  private static final AtomicInteger NEXT_ISBN = new AtomicInteger(1000);

  Answer created(Person staff, String form) {
    Answer made = call("POST", "/v1/books", staff, form);
    if (made.status() != 201) {
      throw new IllegalStateException(made.raw().body());
    }
    return made;
  }

  String published(Person staff, String form) {
    String id = created(staff, form).text("id");
    Answer shown = call("POST", "/v1/books/" + id + "/publication", staff, null);
    if (shown.status() != 200) {
      throw new IllegalStateException(shown.raw().body());
    }
    return id;
  }

  /** Whether an event on the topic matches, within 30 seconds. */
  static boolean seen(String topic, Predicate<byte[]> wanted) {
    Properties p = new Properties();
    p.put(ConsumerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ConsumerConfig.GROUP_ID_CONFIG, "test-" + UUID.randomUUID());
    p.put(ConsumerConfig.AUTO_OFFSET_RESET_CONFIG, "earliest");
    p.put(ConsumerConfig.KEY_DESERIALIZER_CLASS_CONFIG, StringDeserializer.class);
    p.put(ConsumerConfig.VALUE_DESERIALIZER_CLASS_CONFIG, ByteArrayDeserializer.class);
    try (KafkaConsumer<String, byte[]> consumer = new KafkaConsumer<>(p)) {
      consumer.subscribe(List.of(topic));
      long until = System.currentTimeMillis() + 30_000;
      while (System.currentTimeMillis() < until) {
        for (var record : consumer.poll(Duration.ofMillis(500))) {
          if (wanted.test(record.value())) {
            return true;
          }
        }
      }
      return false;
    }
  }

  /** The real time plus however far a test moved it. */
  static final class TestClock extends Clock {

    private volatile Duration offset = Duration.ZERO;

    void advance(Duration by) {
      offset = offset.plus(by);
    }

    void reset() {
      offset = Duration.ZERO;
    }

    @Override
    public Instant instant() {
      return Instant.now().plus(offset);
    }

    @Override
    public ZoneId getZone() {
      return ZoneOffset.UTC;
    }

    @Override
    public Clock withZone(ZoneId zone) {
      throw new UnsupportedOperationException("books works in UTC");
    }
  }
}

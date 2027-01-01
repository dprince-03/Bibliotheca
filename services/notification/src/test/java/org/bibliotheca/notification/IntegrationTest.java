package org.bibliotheca.notification;

import bibliotheca.common.v1.EnvelopeOuterClass.Envelope;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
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
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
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
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.mongodb.MongoDBContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;

/**
 * The running service with real MongoDB, Kafka and RabbitMQ, and a key set served the way auth
 * serves it. Started once for every test class, so Spring reuses one context.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTest {

  static final MongoDBContainer MONGO = new MongoDBContainer("mongo:8");
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management");
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  static final RSAKey KEY;
  static final HttpServer JWKS;
  static final KafkaProducer<String, byte[]> PRODUCER;
  static final FakeAuth AUTH = new FakeAuth();
  static final TestClock CLOCK = new TestClock();

  static {
    Startables.deepStart(MONGO, KAFKA, RABBIT).join();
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
      JWKS.createContext("/v1/internal/", AUTH);
      JWKS.start();
    } catch (Exception e) {
      throw new ExceptionInInitializerError(e);
    }
    Properties p = new Properties();
    p.put(ProducerConfig.BOOTSTRAP_SERVERS_CONFIG, KAFKA.getBootstrapServers());
    p.put(ProducerConfig.KEY_SERIALIZER_CLASS_CONFIG, StringSerializer.class);
    p.put(ProducerConfig.VALUE_SERIALIZER_CLASS_CONFIG, ByteArraySerializer.class);
    PRODUCER = new KafkaProducer<>(p);
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    // The way a deploy does, through the environment variables, so a wrong property name fails.
    registry.add("MONGODB_URI", () -> MONGO.getConnectionString() + "/notification");
    registry.add("KAFKA_BOOTSTRAP_SERVERS", KAFKA::getBootstrapServers);
    registry.add("RABBITMQ_HOST", RABBIT::getHost);
    registry.add("RABBITMQ_PORT", RABBIT::getAmqpPort);
    registry.add("RABBITMQ_USER", RABBIT::getAdminUsername);
    registry.add("RABBITMQ_PASSWORD", RABBIT::getAdminPassword);
    registry.add("AUTH_URL", () -> "http://127.0.0.1:" + JWKS.getAddress().getPort());
    registry.add("SERVICE_SECRET", () -> FakeAuth.SECRET);
    registry.add(
        "bibliotheca.security.jwk-set-uri",
        () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/v1/jwks");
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

  /** A reader's token, as auth issues it. */
  static String token(UUID account) {
    return token(account.toString(), "test-audience");
  }

  /** A service token, as auth signs it for its own calls. */
  static String serviceToken(String caller) {
    return token(caller, "notification");
  }

  private static String token(String subject, String audience) {
    try {
      JWTClaimsSet claims =
          new JWTClaimsSet.Builder()
              .subject(subject)
              .audience(audience)
              .expirationTime(new Date(System.currentTimeMillis() + 600_000))
              .claim("roles", List.of())
              .build();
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

  HttpResponse<String> call(String method, String path, UUID account, String body)
      throws Exception {
    return send(method, path, account == null ? null : token(account), body);
  }

  HttpResponse<String> send(String method, String path, String token, String body)
      throws Exception {
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header(
                "Content-Type",
                method.equals("PATCH") ? "application/merge-patch+json" : "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
    if (token != null) {
      request.header("Authorization", "Bearer " + token);
    }
    return http.send(request.build(), HttpResponse.BodyHandlers.ofString());
  }

  static void publish(String topic, String key, byte[] message) {
    try {
      PRODUCER.send(new ProducerRecord<>(topic, key, message)).get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** auth's internal paths: a token for the right secret, and the addresses a test adds. */
  static final class FakeAuth implements HttpHandler {

    static final String SECRET = "test-only-secret";
    private static final String BASIC =
        "Basic "
            + Base64.getEncoder()
                .encodeToString(("notification:" + SECRET).getBytes(StandardCharsets.UTF_8));

    final Map<UUID, String> verified = new ConcurrentHashMap<>();
    final Map<UUID, String> unverified = new ConcurrentHashMap<>();
    final AtomicInteger failuresLeft = new AtomicInteger();

    @Override
    public void handle(HttpExchange exchange) throws IOException {
      String path = exchange.getRequestURI().getPath();
      String authorization = exchange.getRequestHeaders().getFirst("Authorization");
      if (path.equals("/v1/internal/service-tokens")) {
        boolean right = BASIC.equals(authorization);
        answer(exchange, right ? 200 : 401, "{\"access_token\":\"st\",\"expires_in\":60}");
      } else if (!"Bearer st".equals(authorization)) {
        answer(exchange, 401, "{}");
      } else if (failuresLeft.getAndUpdate(n -> Math.max(0, n - 1)) > 0) {
        answer(exchange, 503, "{}");
      } else {
        UUID account = UUID.fromString(path.split("/")[4]);
        String email = verified.getOrDefault(account, unverified.get(account));
        answer(
            exchange,
            email == null ? 404 : 200,
            "{\"email\":\"" + email + "\",\"verified\":" + verified.containsKey(account) + "}");
      }
    }

    private static void answer(HttpExchange exchange, int status, String body) throws IOException {
      byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
      exchange.sendResponseHeaders(status, bytes.length);
      exchange.getResponseBody().write(bytes);
      exchange.close();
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
      throw new UnsupportedOperationException("notification works in UTC");
    }
  }

  static Envelope envelope(String producer) {
    return Envelope.newBuilder()
        .setEventId(Ids.newId().toString())
        .setOccurredAt(Instant.now().toString())
        .setProducer(producer)
        .build();
  }
}

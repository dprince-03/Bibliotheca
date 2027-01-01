package org.bibliotheca.files;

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
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Predicate;
import org.apache.kafka.clients.consumer.ConsumerConfig;
import org.apache.kafka.clients.consumer.KafkaConsumer;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArrayDeserializer;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringDeserializer;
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
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.lifecycle.Startables;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import org.testcontainers.utility.DockerImageName;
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
      new PostgreSQLContainer(DockerImageName.parse("postgres:18-alpine"))
          .withInitScript("init-app-role.sql");
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  static final RSAKey KEY;
  static final HttpServer JWKS;
  static final KafkaProducer<String, byte[]> PRODUCER;
  static final TestClock CLOCK = new TestClock();

  static final RabbitMQContainer RABBIT =
      new RabbitMQContainer(DockerImageName.parse("rabbitmq:4-management"));

  /** With a key set, it refuses requests without a good signature, as real storage does. */
  static final GenericContainer<?> STORAGE =
      new GenericContainer<>(DockerImageName.parse("chrislusf/seaweedfs:4.47"))
          .withCommand("server", "-s3", "-dir=/data", "-ip.bind=0.0.0.0")
          .withEnv("AWS_ACCESS_KEY_ID", "test-key")
          .withEnv("AWS_SECRET_ACCESS_KEY", "test-secret-key")
          .withExposedPorts(8333)
          .waitingFor(Wait.forLogMessage(".*Start Seaweed S3 API Server.*", 1));

  /** What library was asked about who may download. */
  static final List<String> QUESTIONS = new CopyOnWriteArrayList<>();

  static volatile String ownerAnswer = "{\"allowed\": true}";

  static {
    Startables.deepStart(POSTGRES, KAFKA, RABBIT, STORAGE).join();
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
      // auth's service tokens, and library's answer about who may download, as its contract says.
      JWKS.createContext(
          "/v1/internal/",
          exchange -> {
            String path = exchange.getRequestURI().getPath();
            String sent =
                new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            String from = exchange.getRequestHeaders().getFirst("Authorization");
            byte[] answer = {};
            int status;
            if (path.equals("/v1/internal/service-tokens")) {
              boolean known =
                  from.equals(
                      "Basic "
                          + Base64.getEncoder()
                              .encodeToString(
                                  "files:test-secret".getBytes(StandardCharsets.UTF_8)));
              status = known && sent.contains("\"library\"") ? 200 : 401;
              answer =
                  "{\"access_token\": \"service-token\", \"expires_in\": 60}"
                      .getBytes(StandardCharsets.UTF_8);
            } else {
              status = from.equals("Bearer service-token") ? 200 : 401;
              QUESTIONS.add(sent);
              answer = ownerAnswer.getBytes(StandardCharsets.UTF_8);
            }
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.sendResponseHeaders(status, answer.length);
            exchange.getResponseBody().write(answer);
            exchange.close();
          });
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
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", () -> "app_user");
    registry.add("spring.datasource.password", () -> "app_password");
    registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    registry.add(
        "bibliotheca.security.jwk-set-uri",
        () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/v1/jwks");
  }

  @DynamicPropertySource
  static void otherServices(DynamicPropertyRegistry registry) {
    String url = "http://127.0.0.1:" + JWKS.getAddress().getPort();
    registry.add("bibliotheca.service-calls.auth-url", () -> url);
    registry.add("bibliotheca.files.owners.library", () -> url);
    registry.add("bibliotheca.service-calls.secret", () -> "test-secret");
    registry.add(
        "bibliotheca.files.storage.endpoint",
        () -> "http://" + STORAGE.getHost() + ":" + STORAGE.getMappedPort(8333));
    registry.add("bibliotheca.files.storage.access-key", () -> "test-key");
    registry.add("bibliotheca.files.storage.secret-key", () -> "test-secret-key");
    registry.add("bibliotheca.files.storage.create-buckets", () -> "true");
    registry.add("spring.rabbitmq.host", RABBIT::getHost);
    registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
    registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
    registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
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

  static String token(Person person) {
    try {
      JWTClaimsSet claims =
          new JWTClaimsSet.Builder()
              .subject(person.account().toString())
              .audience("test-audience")
              .expirationTime(new Date(System.currentTimeMillis() + 600_000))
              .claim("roles", person.roles())
              .claim("tenant_id", person.tenant() == null ? null : person.tenant().toString())
              .claim("email_verified", person.emailVerified())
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
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
    if (person != null) {
      request.header("Authorization", "Bearer " + token(person));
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

  static final byte[] PDF = "%PDF-1.7 a registration document".getBytes(StandardCharsets.UTF_8);

  /** An upload that was asked for: its ID, and where to send the file. */
  record Ticket(UUID id, URI url) {}

  Ticket ticket(Person person, int bytes) {
    Answer a = call("POST", "/v1/uploads", person, upload("application/pdf", bytes));
    if (a.status() != 201) {
      throw new IllegalStateException(a.raw().body());
    }
    return new Ticket(UUID.fromString(a.text("id")), URI.create(a.text("url")));
  }

  static String upload(String contentType, long bytes) {
    return "{\"purpose\": \"library_document\", \"content_type\": \"%s\", \"size_bytes\": %d}"
        .formatted(contentType, bytes);
  }

  /** Straight to storage, as a client does. */
  int send(URI url, String contentType, byte[] body) {
    return storage(
            HttpRequest.newBuilder(url)
                .header("Content-Type", contentType)
                .PUT(HttpRequest.BodyPublishers.ofByteArray(body)))
        .statusCode();
  }

  HttpResponse<byte[]> storage(HttpRequest.Builder request) {
    try {
      return http.send(request.build(), HttpResponse.BodyHandlers.ofByteArray());
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
  }

  /** Uploaded and said to be done. */
  UUID uploaded(Person person, byte[] body) {
    Ticket t = ticket(person, body.length);
    if (send(t.url(), "application/pdf", body) != 200) {
      throw new IllegalStateException("storage refused the file");
    }
    Answer done = call("POST", "/v1/uploads/" + t.id() + "/completion", person, null);
    if (!"checking".equals(done.text("status"))) {
      throw new IllegalStateException(done.raw().body());
    }
    return t.id();
  }

  static void publish(String topic, String key, byte[] message) {
    try {
      PRODUCER.send(new ProducerRecord<>(topic, key, message)).get();
    } catch (Exception e) {
      throw new IllegalStateException(e);
    }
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
      throw new UnsupportedOperationException("files works in UTC");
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

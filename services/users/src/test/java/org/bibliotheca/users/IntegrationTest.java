package org.bibliotheca.users;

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
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import org.apache.kafka.clients.producer.KafkaProducer;
import org.apache.kafka.clients.producer.ProducerConfig;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;

/**
 * The running service with real PostgreSQL and Kafka, and a key set served the way auth serves it.
 * Started once for every test class, so Spring reuses one context.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTest {

  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  static final RSAKey KEY;
  static final HttpServer JWKS;
  static final KafkaProducer<String, byte[]> PRODUCER;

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
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    registry.add(
        "bibliotheca.security.jwk-set-uri",
        () -> "http://127.0.0.1:" + JWKS.getAddress().getPort() + "/v1/jwks");
  }

  @LocalServerPort int port;

  final HttpClient http = HttpClient.newHttpClient();

  /** A reader's token, as auth issues it. */
  static String token(UUID account) {
    try {
      JWTClaimsSet claims =
          new JWTClaimsSet.Builder()
              .subject(account.toString())
              .audience("test-audience")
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
    HttpRequest.Builder request =
        HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
            .header("Content-Type", "application/merge-patch+json")
            .method(
                method,
                body == null
                    ? HttpRequest.BodyPublishers.noBody()
                    : HttpRequest.BodyPublishers.ofString(body));
    if (account != null) {
      request.header("Authorization", "Bearer " + token(account));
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

  static Envelope envelope(String producer) {
    return Envelope.newBuilder()
        .setEventId(Ids.newId().toString())
        .setOccurredAt(Instant.now().toString())
        .setProducer(producer)
        .build();
  }
}

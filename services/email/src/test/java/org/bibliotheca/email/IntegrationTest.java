package org.bibliotheca.email;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.SpringBootTest.WebEnvironment;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.kafka.KafkaContainer;
import org.testcontainers.postgresql.PostgreSQLContainer;
import org.testcontainers.rabbitmq.RabbitMQContainer;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * The running service with real PostgreSQL, Kafka and RabbitMQ, and Mailpit as the mail server.
 * Started once for every test class, so Spring reuses one context.
 */
@SpringBootTest(webEnvironment = WebEnvironment.RANDOM_PORT)
@ActiveProfiles("test")
abstract class IntegrationTest {

  static final PostgreSQLContainer POSTGRES = new PostgreSQLContainer("postgres:18-alpine");
  static final KafkaContainer KAFKA = new KafkaContainer("apache/kafka:4.0.0");
  static final RabbitMQContainer RABBIT = new RabbitMQContainer("rabbitmq:4-management");

  static final GenericContainer<?> MAILPIT =
      new GenericContainer<>("axllent/mailpit:v1.35.1")
          .withExposedPorts(1025, 8025)
          .withEnv("MP_ENABLE_CHAOS", "true") // refuses mail when a test asks it to
          .waitingFor(Wait.forHttp("/readyz").forPort(8025));

  static {
    java.util.stream.Stream.of(POSTGRES, KAFKA, RABBIT, MAILPIT)
        .parallel()
        .forEach(GenericContainer::start);
  }

  @DynamicPropertySource
  static void properties(DynamicPropertyRegistry registry) {
    registry.add("spring.datasource.url", POSTGRES::getJdbcUrl);
    registry.add("spring.datasource.username", POSTGRES::getUsername);
    registry.add("spring.datasource.password", POSTGRES::getPassword);
    registry.add("spring.kafka.bootstrap-servers", KAFKA::getBootstrapServers);
    registry.add("spring.rabbitmq.host", RABBIT::getHost);
    registry.add("spring.rabbitmq.port", RABBIT::getAmqpPort);
    registry.add("spring.rabbitmq.username", RABBIT::getAdminUsername);
    registry.add("spring.rabbitmq.password", RABBIT::getAdminPassword);
    registry.add("spring.mail.host", MAILPIT::getHost);
    registry.add("spring.mail.port", () -> MAILPIT.getMappedPort(1025));
  }

  @LocalServerPort int port;

  static final HttpClient HTTP = HttpClient.newHttpClient();

  /** What the mail server holds for an address, newest first. */
  static JsonNode inbox(String address) throws Exception {
    return mailpit("GET", "/api/v1/search?query=to:%22" + address + "%22", null).get("messages");
  }

  static JsonNode mail(String id) throws Exception {
    return mailpit("GET", "/api/v1/message/" + id, null);
  }

  static JsonNode headers(String id) throws Exception {
    return mailpit("GET", "/api/v1/message/" + id + "/headers", null);
  }

  /** The mail server refuses every address with this SMTP code; 0 stops that. */
  static void refuseAddresses(int code) throws Exception {
    mailpit(
        "PUT",
        "/api/v1/chaos",
        code == 0 ? "{}" : "{\"Recipient\":{\"ErrorCode\":" + code + ",\"Probability\":100}}");
  }

  private static JsonNode mailpit(String method, String path, String body) throws Exception {
    URI uri = URI.create("http://" + MAILPIT.getHost() + ":" + MAILPIT.getMappedPort(8025) + path);
    HttpResponse<String> response =
        HTTP.send(
            HttpRequest.newBuilder(uri)
                .method(
                    method,
                    body == null
                        ? HttpRequest.BodyPublishers.noBody()
                        : HttpRequest.BodyPublishers.ofString(body))
                .build(),
            HttpResponse.BodyHandlers.ofString());
    if (response.statusCode() != 200) {
      throw new IllegalStateException("Mailpit said " + response.statusCode());
    }
    return new ObjectMapper().readTree(response.body());
  }
}

package org.bibliotheca.notification;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/**
 * The service starts against real MongoDB, Kafka and RabbitMQ and answers its probes without a
 * token.
 */
class HealthEndpointsTest extends IntegrationTest {

  @Test
  void answersLivenessAndReadiness() throws Exception {
    assertThat(call("GET", "/healthz", null, null).statusCode()).isEqualTo(200);
    assertThat(call("GET", "/readyz", null, null).statusCode()).isEqualTo(200);
  }
}

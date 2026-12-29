package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The service starts against a real database and answers its probes. */
class HealthEndpointsTest extends IntegrationTest {

  @Test
  void answersLivenessAndReadiness() throws Exception {
    assertThat(get("/healthz").statusCode()).isEqualTo(200);
    assertThat(get("/readyz").statusCode()).isEqualTo(200);
  }
}

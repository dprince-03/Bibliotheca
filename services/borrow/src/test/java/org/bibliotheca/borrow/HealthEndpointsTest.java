package org.bibliotheca.borrow;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

/** The service starts against real PostgreSQL and Kafka and answers its probes without a token. */
class HealthEndpointsTest extends IntegrationTest {

  @Test
  void answersLivenessAndReadiness() {
    assertThat(call("GET", "/healthz", null, null).status()).isEqualTo(200);
    assertThat(call("GET", "/readyz", null, null).status()).isEqualTo(200);
  }

  @Test
  void theDatabaseKeepsOrganisationsApart() {
    checkDatabaseProtection();
  }
}

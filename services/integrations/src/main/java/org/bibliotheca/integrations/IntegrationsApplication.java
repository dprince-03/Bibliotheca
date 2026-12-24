package org.bibliotheca.integrations;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * Entry point of the integrations service: aPI keys, webhook subscriptions, signed deliveries,
 * delivery log.
 */
@SpringBootApplication
public class IntegrationsApplication {

  public static void main(String[] args) {
    SpringApplication.run(IntegrationsApplication.class, args);
  }
}

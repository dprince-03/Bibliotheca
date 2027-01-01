package org.bibliotheca.notification.config;

import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.bibliotheca.notification.application.AddressBook;
import org.bibliotheca.notification.infrastructure.AuthAddressBook;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** How notification reaches auth. */
@Configuration(proxyBeanMethods = false)
class AddressBookConfig {

  /**
   * @throws IllegalStateException without a secret: every email would fail, so better not to start
   */
  @Bean
  AddressBook addressBook(
      @Value("${bibliotheca.notification.auth-url}") String authUrl,
      @Value("${bibliotheca.notification.service-secret}") String secret) {
    if (secret.isBlank()) {
      throw new IllegalStateException(
          "SERVICE_SECRET must be set: auth gives no address without it (ADR 0024)");
    }
    HttpClient http =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    return new AuthAddressBook(http, URI.create(authUrl), Duration.ofSeconds(2), secret);
  }
}

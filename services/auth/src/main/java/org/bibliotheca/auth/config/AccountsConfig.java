package org.bibliotheca.auth.config;

import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.bibliotheca.auth.application.BreachedPasswords;
import org.bibliotheca.auth.application.Links;
import org.bibliotheca.auth.application.NewPasswords;
import org.bibliotheca.auth.application.PasswordHasher;
import org.bibliotheca.auth.infrastructure.PwnedPasswords;
import org.bibliotheca.auth.infrastructure.StandInAccountMessages;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Sign-up's outside parts: the breach check, links, and messages. */
@Configuration(proxyBeanMethods = false)
class AccountsConfig {

  @Bean
  Links links(AuthProperties properties) {
    return new Links(properties.webUrl());
  }

  /** A short timeout: sign-up goes on without the check rather than wait (proposed). */
  @Bean
  BreachedPasswords breachedPasswords(AuthProperties properties, MeterRegistry meters) {
    HttpClient http =
        HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(2))
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    return new PwnedPasswords(
        http, URI.create(properties.breachedPasswordsUrl()), Duration.ofSeconds(2), meters);
  }

  @Bean
  NewPasswords newPasswords(PasswordHasher hasher, BreachedPasswords breached) {
    return new NewPasswords(hasher, breached);
  }

  /** Until notification exists (decision F): see StandInAccountMessages. */
  @Bean
  StandInAccountMessages accountMessages(AuthProperties properties) {
    return new StandInAccountMessages(properties.devMailbox());
  }
}

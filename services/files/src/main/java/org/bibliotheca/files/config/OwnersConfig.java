package org.bibliotheca.files.config;

import java.net.http.HttpClient;
import java.time.Duration;
import org.bibliotheca.files.application.FileOwners;
import org.bibliotheca.files.infrastructure.HttpFileOwners;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
class OwnersConfig {

  /** Two calls, a token and the question, have to fit in the gateway's 2 seconds. */
  private static final Duration TIMEOUT = Duration.ofMillis(800);

  @Bean
  FileOwners fileOwners(FilesProperties properties) {
    HttpClient http =
        HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    return new HttpFileOwners(
        http, properties.authUrl(), properties.owners(), TIMEOUT, properties.serviceSecret());
  }
}

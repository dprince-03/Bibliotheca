package org.bibliotheca.auth.config;

import java.time.Clock;
import org.bibliotheca.auth.application.SigningKeys;
import org.bibliotheca.auth.domain.RotationPolicy;
import org.bibliotheca.auth.infrastructure.SecretBox;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The master key, the rotation policy, and when keys rotate. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(AuthProperties.class)
@EnableScheduling
class KeysConfig {

  @Bean
  SecretBox secretBox(AuthProperties properties) {
    return SecretBox.fromBase64(properties.masterKey());
  }

  @Bean
  RotationPolicy rotationPolicy(AuthProperties properties) {
    AuthProperties.Keys keys = properties.keys();
    return new RotationPolicy(keys.signingPeriod(), keys.publishLead(), keys.publishGrace());
  }

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  /** Before the service is ready, so the first token and key set request find a key. */
  @Bean
  ApplicationRunner rotateOnStart(SigningKeys keys) {
    return args -> keys.rotate();
  }

  /** Hourly checks are plenty: a new key is made a day before it is needed. */
  @Component
  static class KeyJobs {

    private final SigningKeys keys;

    KeyJobs(SigningKeys keys) {
      this.keys = keys;
    }

    @Scheduled(initialDelayString = "PT1H", fixedDelayString = "PT1H")
    void rotate() {
      keys.rotate();
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    void reload() {
      keys.reload();
    }
  }
}

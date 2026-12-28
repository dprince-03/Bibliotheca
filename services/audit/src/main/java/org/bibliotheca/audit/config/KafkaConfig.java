package org.bibliotheca.audit.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** How the event listener copes with failures. */
@Configuration(proxyBeanMethods = false)
class KafkaConfig {

  /**
   * Audit must not lose a record, so a failed event is retried until it succeeds: 1 second, then
   * doubling to at most 1 minute between tries. Invalid events never reach this: the listener skips
   * them. Spring Boot gives this handler to the listener container.
   */
  @Bean
  DefaultErrorHandler retryUntilRecorded() {
    ExponentialBackOff backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxInterval(60_000);
    return new DefaultErrorHandler(backOff); // no maximum elapsed time: retry forever
  }
}

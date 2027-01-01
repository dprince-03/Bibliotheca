package org.bibliotheca.notification.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** How the event listeners cope with failures. */
@Configuration(proxyBeanMethods = false)
class KafkaConfig {

  /**
   * A required message or an erasure must not be lost, so a failed event is retried until it
   * succeeds: 1 second, then doubling to at most 1 minute between tries. Unreadable events never
   * reach this: the listener skips them.
   */
  @Bean
  DefaultErrorHandler retryUntilHandled() {
    ExponentialBackOff backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxInterval(60_000);
    return new DefaultErrorHandler(backOff);
  }
}

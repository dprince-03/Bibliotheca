package org.bibliotheca.platform.events;

import io.micrometer.core.instrument.MeterRegistry;
import org.bibliotheca.platform.tenancy.PlatformJdbcAutoConfiguration;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.kafka.autoconfigure.KafkaAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.kafka.listener.CommonErrorHandler;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.util.backoff.ExponentialBackOff;

/** For services that listen to Kafka and keep their data in PostgreSQL. */
@AutoConfiguration(
    after = PlatformJdbcAutoConfiguration.class,
    afterName =
        "org.springframework.boot.micrometer.metrics.autoconfigure.CompositeMeterRegistryAutoConfiguration",
    before = KafkaAutoConfiguration.class)
@ConditionalOnClass({CommonErrorHandler.class, MeterRegistry.class})
@ConditionalOnBean({ProcessedEvents.class, MeterRegistry.class})
public class PlatformListenersAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  EventHandling eventHandling(ProcessedEvents processed, MeterRegistry meters) {
    return new EventHandling(processed, meters);
  }

  /**
   * Retries a failed event until it succeeds: 1 second, then doubling to at most 1 minute between
   * tries. An event must not be lost, and those after it must not overtake it.
   */
  @Bean
  @ConditionalOnMissingBean(CommonErrorHandler.class)
  DefaultErrorHandler retryUntilHandled() {
    ExponentialBackOff backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxInterval(60_000);
    return new DefaultErrorHandler(backOff);
  }
}

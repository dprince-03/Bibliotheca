package org.bibliotheca.files.config;

import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.concurrent.atomic.AtomicLong;
import org.bibliotheca.files.application.Sweep;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The queues shared with the Rust worker, and the clean-up. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class JobsConfig {

  private static final String ANSWERS = "files.scan-record.requested.v1";

  /** The worker declares it exactly like this, or RabbitMQ refuses whoever comes second. */
  @Bean
  Queue scanRequests() {
    return QueueBuilder.durable("files.scan.requested.v1").build();
  }

  /** The worker only sends to it, and does not declare it. */
  @Bean
  Queue scanAnswers() {
    return QueueBuilder.durable(ANSWERS)
        .deadLetterExchange("")
        .deadLetterRoutingKey(ANSWERS + ".dlq")
        .build();
  }

  @Bean
  Queue deadScanAnswers() {
    return QueueBuilder.durable(ANSWERS + ".dlq").build();
  }

  @Component
  static class Schedule {

    private static final Logger log = LoggerFactory.getLogger(Schedule.class);

    private final Sweep sweep;
    private final AtomicLong oldestWait = new AtomicLong();

    Schedule(Sweep sweep, MeterRegistry meters) {
      this.sweep = sweep;
      Gauge.builder("files.scans.oldest.wait", oldestWait, AtomicLong::get)
          .baseUnit("seconds")
          .description("How long the scan that has waited longest has waited")
          .register(meters);
    }

    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1M")
    void askAgain() {
      oldestWait.set(sweep.oldestWait().toSeconds());
      int sent = sweep.askAgain();
      if (sent > 0) {
        log.warn("Asked again for {} scans that got no answer", sent);
      }
    }

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT1M")
    void clear() {
      sweep.clear();
    }
  }
}

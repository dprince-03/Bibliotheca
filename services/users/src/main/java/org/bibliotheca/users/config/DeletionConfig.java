package org.bibliotheca.users.config;

import java.time.Clock;
import org.bibliotheca.users.application.Deletions;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** The clock, and the sweep that erases accounts whose 30-day wait is over (ACC-07). */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class DeletionConfig {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Component
  static class DeletionSweep {

    private static final Logger log = LoggerFactory.getLogger(DeletionSweep.class);

    private final Deletions deletions;

    DeletionSweep(Deletions deletions) {
      this.deletions = deletions;
    }

    /** Hourly, so an account is erased at most an hour after its wait ends. */
    @Scheduled(initialDelayString = "PT1M", fixedDelayString = "PT1H")
    void run() {
      int erased = deletions.sweep();
      if (erased > 0) {
        log.info("Erased {} accounts whose deletion wait was over", erased);
      }
    }
  }
}

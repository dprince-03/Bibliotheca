package org.bibliotheca.platform.events;

import java.time.Clock;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.context.annotation.Bean;
import org.springframework.core.env.Environment;

/** Envelopes for the events and jobs this service sends, named after the service. */
@AutoConfiguration
public class PlatformEventsAutoConfiguration {

  @Bean
  @ConditionalOnMissingBean
  EventEnvelopes eventEnvelopes(Environment environment, ObjectProvider<Clock> clock) {
    String producer = environment.getRequiredProperty("spring.application.name");
    return new EventEnvelopes(producer, clock.getIfAvailable(Clock::systemUTC));
  }
}

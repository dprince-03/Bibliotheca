package org.bibliotheca.library.config;

import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import org.bibliotheca.library.application.InvitationMessages;
import org.bibliotheca.library.application.Invitations;
import org.bibliotheca.library.infrastructure.HttpInvitationMessages;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/** Sending invitations, and removing old ones. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
class InvitationsConfig {

  @Bean
  InvitationMessages invitationMessages(
      ServiceCalls calls,
      @Value("${bibliotheca.library.notification-url}") URI notification,
      @Value("${bibliotheca.library.web-url}") String webUrl,
      MeterRegistry meters) {
    return new HttpInvitationMessages(calls, notification, webUrl, meters);
  }

  @Component
  static class InvitationSweep {

    private static final Logger log = LoggerFactory.getLogger(InvitationSweep.class);

    private final Invitations invitations;

    InvitationSweep(Invitations invitations) {
      this.invitations = invitations;
    }

    @Scheduled(initialDelayString = "PT2M", fixedDelayString = "PT1H")
    void run() {
      int removed = invitations.sweep();
      if (removed > 0) {
        log.info("Removed {} old invitations", removed);
      }
    }
  }
}

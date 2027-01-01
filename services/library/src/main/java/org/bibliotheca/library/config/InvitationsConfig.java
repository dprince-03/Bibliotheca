package org.bibliotheca.library.config;

import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.Duration;
import org.bibliotheca.library.application.InvitationMessages;
import org.bibliotheca.library.application.Invitations;
import org.bibliotheca.library.infrastructure.HttpInvitationMessages;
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

  /** Two calls, a token and the message, have to fit in the gateway's 2 seconds. */
  private static final Duration TIMEOUT = Duration.ofMillis(800);

  @Bean
  InvitationMessages invitationMessages(
      @Value("${bibliotheca.library.auth-url}") URI auth,
      @Value("${bibliotheca.library.notification-url}") URI notification,
      @Value("${bibliotheca.library.web-url}") String webUrl,
      @Value("${bibliotheca.library.service-secret}") String secret,
      MeterRegistry meters) {
    HttpClient http =
        HttpClient.newBuilder()
            .connectTimeout(TIMEOUT)
            .followRedirects(HttpClient.Redirect.NEVER)
            .build();
    return new HttpInvitationMessages(http, auth, notification, webUrl, TIMEOUT, secret, meters);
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

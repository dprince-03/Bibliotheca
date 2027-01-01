package org.bibliotheca.email.infrastructure;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import java.time.Clock;
import org.bibliotheca.email.application.History;
import org.bibliotheca.email.application.Mailer;
import org.bibliotheca.email.application.Sending;
import org.bibliotheca.email.config.EmailProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.util.backoff.ExponentialBackOff;

/** The queues, the mail server and the clean-up. */
@Configuration(proxyBeanMethods = false)
@EnableScheduling
@EnableConfigurationProperties(EmailProperties.class)
class EmailConfig {

  @Bean
  Clock clock() {
    return Clock.systemUTC();
  }

  @Bean
  Declarables emailQueues(EmailProperties properties) {
    return EmailQueues.all(properties.retryDelays());
  }

  @Bean
  EmailWorker emailWorker(
      Sending sending, RabbitTemplate rabbit, EmailProperties properties, MeterRegistry meters) {
    return new EmailWorker(sending, rabbit, properties.retryDelays(), meters);
  }

  /**
   * @throws IllegalStateException if the provider's password would cross the network unprotected
   */
  @Bean
  Mailer mailer(
      JavaMailSender smtp,
      EmailProperties properties,
      @Value("${spring.mail.password}") String password,
      @Value("${spring.mail.properties.mail.smtp.ssl.enable}") boolean tls)
      throws AddressException {
    if (!password.isEmpty() && !tls) {
      throw new IllegalStateException("SMTP_PASSWORD is set, so SMTP_TLS must be true");
    }
    return new SmtpMailer(smtp, new InternetAddress(properties.from(), true));
  }

  /** An erasure must not be lost: tried again after 1 second, doubling to at most 1 minute. */
  @Bean
  DefaultErrorHandler retryUntilHandled() {
    ExponentialBackOff backOff = new ExponentialBackOff(1_000, 2.0);
    backOff.setMaxInterval(60_000);
    return new DefaultErrorHandler(backOff);
  }

  @Bean
  CleanUp cleanUp(History history) {
    return new CleanUp(history);
  }

  /** Every copy of the service may run it at once: the others find nothing left to delete. */
  static final class CleanUp {

    private static final Logger log = LoggerFactory.getLogger(CleanUp.class);

    private final History history;

    CleanUp(History history) {
      this.history = history;
    }

    @Scheduled(initialDelayString = "PT5M", fixedDelayString = "PT24H")
    void run() {
      int removed = history.removeOld();
      if (removed > 0) {
        log.info("Removed {} old deliveries", removed);
      }
    }
  }
}

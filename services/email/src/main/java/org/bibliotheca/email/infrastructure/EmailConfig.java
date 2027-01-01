package org.bibliotheca.email.infrastructure;

import io.micrometer.core.instrument.MeterRegistry;
import jakarta.mail.internet.AddressException;
import jakarta.mail.internet.InternetAddress;
import org.bibliotheca.email.application.Mailer;
import org.bibliotheca.email.application.Sending;
import org.bibliotheca.email.config.EmailProperties;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.mail.javamail.JavaMailSender;

/** The queues and the mail server. */
@Configuration(proxyBeanMethods = false)
@EnableConfigurationProperties(EmailProperties.class)
class EmailConfig {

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
}

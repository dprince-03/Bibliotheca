package org.bibliotheca.notification.infrastructure;

import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.QueueBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * The queues this service sends to, made if they don't exist, so a job sent before the email
 * service first starts is kept. The email service declares them the same way.
 */
@Configuration(proxyBeanMethods = false)
class QueuesConfig {

  @Bean
  Queue urgentEmails() {
    return QueueBuilder.durable(RabbitEmailQueue.URGENT).build();
  }

  @Bean
  Queue bulkEmails() {
    return QueueBuilder.durable(RabbitEmailQueue.BULK).build();
  }
}

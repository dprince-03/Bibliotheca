package org.bibliotheca.email.infrastructure;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import org.springframework.amqp.core.Declarable;
import org.springframework.amqp.core.Declarables;
import org.springframework.amqp.core.QueueBuilder;

/**
 * The queues (docs/EVENTS_AND_JOBS.md). Urgent and bulk each have one retry queue per wait, where a
 * job sits until its time is up and RabbitMQ puts it back, and one dead-letter queue. One queue per
 * wait, because RabbitMQ only lets go of the job at the front: a 6-hour wait would hold up a
 * 30-second one behind it.
 */
final class EmailQueues {

  static final String JOB = "email.send.requested.v1";
  static final String URGENT = JOB + ".urgent";
  static final String BULK = JOB + ".bulk";
  static final String DEAD = ".dlq";

  /**
   * A dead job holds an address and maybe a link, so it does not stay for ever (proposed
   * 2027-01-01).
   */
  static final Duration DEAD_KEPT = Duration.ofDays(7);

  private EmailQueues() {}

  static String retry(String queue, Duration wait) {
    return queue + ".retry." + wait.toSeconds() + "s";
  }

  static String dead(String queue) {
    return queue + DEAD;
  }

  static Declarables all(List<Duration> waits) {
    List<Declarable> queues = new ArrayList<>();
    for (String queue : List.of(URGENT, BULK)) {
      // Exactly as notification declares it, or RabbitMQ refuses whoever comes second.
      queues.add(QueueBuilder.durable(queue).build());
      for (Duration wait : waits) {
        queues.add(
            QueueBuilder.durable(retry(queue, wait))
                .ttl(Math.toIntExact(wait.toMillis()))
                .deadLetterExchange("")
                .deadLetterRoutingKey(queue)
                .build());
      }
      queues.add(
          QueueBuilder.durable(dead(queue)).ttl(Math.toIntExact(DEAD_KEPT.toMillis())).build());
    }
    return new Declarables(queues);
  }
}

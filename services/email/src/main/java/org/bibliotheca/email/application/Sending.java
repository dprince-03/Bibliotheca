package org.bibliotheca.email.application;

import io.micrometer.core.instrument.MeterRegistry;
import java.util.Optional;
import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent;
import org.bibliotheca.email.domain.NotSent.Reason;
import org.bibliotheca.email.domain.Rendered;
import org.bibliotheca.email.domain.Templates;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sends an email once. The history says what was sent, and the provider is given the email's ID, so
 * a repeat in the moment between the two is caught there.
 */
@Service
public class Sending {

  private static final Logger log = LoggerFactory.getLogger(Sending.class);

  private final Deliveries deliveries;
  private final DeliveryEvents events;
  private final Mailer mailer;
  private final MeterRegistry meters;
  private final TransactionTemplate transactions;
  private final Templates templates = new Templates();

  Sending(
      Deliveries deliveries,
      DeliveryEvents events,
      Mailer mailer,
      MeterRegistry meters,
      TransactionTemplate transactions) {
    this.deliveries = deliveries;
    this.events = events;
    this.mailer = mailer;
    this.meters = meters;
    this.transactions = transactions;
  }

  /**
   * One try. No transaction is open while the mail server answers.
   *
   * @param last whether no try follows this one
   * @return empty if the email is sent, now or before; else why not
   */
  public Optional<Reason> attempt(Email email, boolean last) {
    try {
      if (!deliveries.start(email)) {
        return Optional.empty();
      }
      Rendered words =
          templates.render(email.template(), email.language(), email.link(), email.values());
      mailer.send(email.id(), email.to(), words);
    } catch (NotSent e) {
      return Optional.of(notSent(email, e.reason(), last));
    } catch (RuntimeException e) {
      // Such as the database being down. The message may quote a value, so only the kind is logged.
      log.warn("Email {} hit {}", email.id(), e.getClass().getSimpleName());
      return Optional.of(notSent(email, Reason.UNEXPECTED, last));
    }
    count(email, "sent");
    try {
      deliveries.sent(email.id());
    } catch (RuntimeException e) {
      // It went out: trying again could send it twice, which is worse than a gap in the history.
      log.error("Email {} was sent but not recorded: {}", email.id(), e.getClass().getSimpleName());
    }
    return Optional.empty();
  }

  private Reason notSent(Email email, Reason reason, boolean last) {
    boolean over = last || !reason.temporary();
    count(email, over ? "failed" : "retried");
    log.warn(
        "Email {} ({}) not sent: {}{}",
        email.id(),
        email.template(),
        reason,
        over ? ", given up" : "");
    try {
      if (over) {
        transactions.executeWithoutResult(status -> {
          deliveries.failed(email.id(), reason);
          events.failed(email, reason);
        });
      } else {
        deliveries.retrying(email.id(), reason);
      }
    } catch (RuntimeException e) {
      log.error("Email {}: failure not recorded: {}", email.id(), e.getClass().getSimpleName());
    }
    return reason;
  }

  private void count(Email email, String outcome) {
    // A code nobody knows could be anything, so it is not made a label.
    String template = Templates.codes().contains(email.template()) ? email.template() : "unknown";
    meters.counter("email.deliveries", "template", template, "outcome", outcome).increment();
  }
}

package org.bibliotheca.email.application;

import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent.Reason;

/** Events email publishes, through the outbox, in the caller's transaction. */
public interface DeliveryEvents {

  /** {@code email.delivery.failed.v1}. */
  void failed(Email email, Reason reason);
}

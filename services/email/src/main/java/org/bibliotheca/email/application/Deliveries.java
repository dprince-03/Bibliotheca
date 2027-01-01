package org.bibliotheca.email.application;

import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.email.domain.Email;
import org.bibliotheca.email.domain.NotSent.Reason;

/** The delivery history. It never holds an address, the words or a link. */
public interface Deliveries {

  /**
   * Records one more try.
   *
   * @return false if the email was sent already, so there is nothing to do
   */
  boolean start(Email email);

  void sent(UUID id);

  /** This try failed; another follows. */
  void retrying(UUID id, Reason reason);

  /** Given up on. */
  void failed(UUID id, Reason reason);

  void erase(UUID accountId);

  /**
   * @return how many rows were removed
   */
  int removeBefore(Instant before);
}

package org.bibliotheca.email.application;

import java.util.UUID;
import org.bibliotheca.email.domain.NotSent;
import org.bibliotheca.email.domain.Rendered;

/** The mail server. */
public interface Mailer {

  /**
   * @param id tells the provider a repeat of the same email from a new one
   * @throws NotSent with the reason
   */
  void send(UUID id, String to, Rendered words);
}

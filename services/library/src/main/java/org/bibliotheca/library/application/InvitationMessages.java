package org.bibliotheca.library.application;

import org.bibliotheca.library.domain.EmailAddress;

/** Sends invitations through notification. The link is a secret, so never an event (ADR 0022). */
public interface InvitationMessages {

  /**
   * @return whether notification took it
   */
  boolean send(EmailAddress to, String token, String tenantName, String role);
}

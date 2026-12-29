package org.bibliotheca.auth.application;

import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;

/**
 * Messages to the person that carry a secret link, so they cannot travel in an event. auth hands
 * them straight to notification, which picks the template and queues the email (decision F,
 * docs/BUILD_PLAN.md). Called after the transaction commits.
 */
public interface AccountMessages {

  /** The link that proves the person owns the address. */
  void verifyEmail(UUID accountId, EmailAddress to, String link);

  /**
   * Someone tried to sign up with an address that already has an account. Tells the owner, so
   * sign-up never shows a stranger which addresses have accounts.
   */
  void alreadyRegistered(UUID accountId, EmailAddress to);

  /** Too many failed sign-ins locked the address for a while (a lockout notice). */
  void signInLocked(UUID accountId, EmailAddress to);
}

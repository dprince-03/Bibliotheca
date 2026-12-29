package org.bibliotheca.auth.infrastructure;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bibliotheca.auth.application.AccountMessages;
import org.bibliotheca.auth.domain.EmailAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Stands in for notification until it is built (slice 1, feat/s1-notification). It logs that a
 * message would go, with the account ID only: never the address or the link.
 *
 * <p>Where the dev mailbox is switched on (locally, never in staging or production), it also keeps
 * the last message to each address in memory, so sign-up can be tried by hand.
 */
public final class StandInAccountMessages implements AccountMessages {

  private static final Logger log = LoggerFactory.getLogger(StandInAccountMessages.class);

  /** The last message to one address. */
  public record Sent(String type, UUID accountId, String link) {}

  private final boolean keep;
  private final Map<String, Sent> mailbox = new ConcurrentHashMap<>();

  public StandInAccountMessages(boolean keepForDevMailbox) {
    this.keep = keepForDevMailbox;
  }

  @Override
  public void verifyEmail(UUID accountId, EmailAddress to, String link) {
    send(to, new Sent("verify_email", accountId, link));
  }

  @Override
  public void alreadyRegistered(UUID accountId, EmailAddress to) {
    send(to, new Sent("already_registered", accountId, null));
  }

  @Override
  public void signInLocked(UUID accountId, EmailAddress to) {
    send(to, new Sent("sign_in_locked", accountId, null));
  }

  @Override
  public void resetPassword(UUID accountId, EmailAddress to, String link) {
    send(to, new Sent("reset_password", accountId, link));
  }

  @Override
  public void passwordChanged(UUID accountId, EmailAddress to) {
    send(to, new Sent("password_changed", accountId, null));
  }

  /** Empty unless the dev mailbox is on. */
  public Optional<Sent> last(EmailAddress to) {
    return Optional.ofNullable(mailbox.get(to.key()));
  }

  private void send(EmailAddress to, Sent message) {
    log.info("notification stand-in: {} for account {}", message.type(), message.accountId());
    if (keep) {
      mailbox.put(to.key(), message);
    }
  }
}

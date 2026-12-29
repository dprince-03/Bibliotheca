package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.LinkToken;
import org.bibliotheca.auth.domain.PasswordPolicy;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.transaction.support.TransactionTemplate;

/** Sign-up and email verification (ACC-01). */
@Service
public class Accounts {

  /** How long a verification link works (proposed 2026-12-29). */
  public static final Duration VERIFICATION_LINK_LIFETIME = Duration.ofHours(24);

  private final Credentials credentials;
  private final EmailVerifications verifications;
  private final PasswordHasher hasher;
  private final BreachedPasswords breached;
  private final AccountMessages messages;
  private final AccountEvents events;
  private final Links links;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Accounts(
      Credentials credentials,
      EmailVerifications verifications,
      PasswordHasher hasher,
      BreachedPasswords breached,
      AccountMessages messages,
      AccountEvents events,
      Links links,
      TransactionTemplate transactions,
      Clock clock) {
    this.credentials = credentials;
    this.verifications = verifications;
    this.hasher = hasher;
    this.breached = breached;
    this.messages = messages;
    this.events = events;
    this.links = links;
    this.transactions = transactions;
    this.clock = clock;
  }

  /**
   * Creates an account, or, if the address already has one, tells its owner by email. The caller
   * sees the same answer either way, and the work takes about as long (the password is hashed in
   * both cases), so sign-up does not reveal which addresses have accounts.
   *
   * @throws SignUpRefused if the address or password is not acceptable
   */
  public void register(String rawEmail, String rawPassword) {
    EmailAddress email =
        EmailAddress.parse(rawEmail)
            .orElseThrow(() -> new SignUpRefused("EMAIL_INVALID", "Enter a valid email address."));
    PasswordPolicy.check(rawPassword)
        .ifPresent(problem -> {
          throw new SignUpRefused(
              problem.name(),
              problem == PasswordPolicy.Problem.PASSWORD_TOO_SHORT
                  ? "Use at least " + PasswordPolicy.MIN_LENGTH + " characters."
                  : "Use at most " + PasswordPolicy.MAX_LENGTH + " characters.");
        });
    String password = PasswordPolicy.normalise(rawPassword);
    if (breached.check(password) == BreachedPasswords.Result.BREACHED) {
      throw new SignUpRefused(
          "PASSWORD_BREACHED",
          "This password has appeared in a data breach. Choose a different one.");
    }
    String hash = hasher.hash(password);

    UUID accountId = Ids.newId();
    transactions.executeWithoutResult(status -> {
      if (!credentials.add(accountId, email, hash)) {
        UUID owner = credentials.byEmail(email).orElseThrow().accountId();
        afterCommit(() -> messages.alreadyRegistered(owner, email));
        return;
      }
      events.registered(accountId);
      String link = issueVerification(accountId);
      afterCommit(() -> messages.verifyEmail(accountId, email, link));
    });
  }

  /**
   * Sends a new verification link, if the address has an unverified account. The answer is the same
   * whatever the address, so it reveals nothing.
   */
  public void resendVerification(String rawEmail) {
    EmailAddress.parse(rawEmail)
        .ifPresent(email ->
            transactions.executeWithoutResult(status ->
                credentials
                    .byEmail(email)
                    .filter(c -> c.verifiedAt() == null)
                    .ifPresent(c -> {
                      String link = issueVerification(c.accountId());
                      afterCommit(() -> messages.verifyEmail(c.accountId(), c.email(), link));
                    })));
  }

  /**
   * Uses a verification link. A link works once, and only before it expires.
   *
   * @return false if the link is unknown, used, expired or replaced by a newer one
   */
  public boolean verifyEmail(String token) {
    if (token == null || token.isBlank() || token.length() > 100) {
      return false;
    }
    Instant now = clock.instant();
    return Boolean.TRUE.equals(
        transactions.execute(status ->
            verifications
                .use(LinkToken.hash(token), now)
                .map(account -> {
                  credentials.markVerified(account, now);
                  return true;
                })
                .orElse(false)));
  }

  private String issueVerification(UUID accountId) {
    String token = LinkToken.create();
    verifications.replace(
        accountId, LinkToken.hash(token), clock.instant().plus(VERIFICATION_LINK_LIFETIME));
    return links.verifyEmail(token);
  }

  /** Messages go out only for work that committed: never a link to an account that isn't there. */
  private static void afterCommit(Runnable send) {
    TransactionSynchronizationManager.registerSynchronization(
        new TransactionSynchronization() {
          @Override
          public void afterCommit() {
            send.run();
          }
        });
  }
}

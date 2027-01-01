package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.SecretToken;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Sign-up and email verification (ACC-01). */
@Service
public class Accounts {

  /** How long a verification link works (proposed 2026-12-29). */
  public static final Duration VERIFICATION_LINK_LIFETIME = Duration.ofHours(24);

  private final Credentials credentials;
  private final EmailVerifications verifications;
  private final NewPasswords passwords;
  private final MessageLimits limits;
  private final AccountMessages messages;
  private final AccountEvents events;
  private final Links links;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Accounts(
      Credentials credentials,
      EmailVerifications verifications,
      NewPasswords passwords,
      MessageLimits limits,
      AccountMessages messages,
      AccountEvents events,
      Links links,
      TransactionTemplate transactions,
      Clock clock) {
    this.credentials = credentials;
    this.verifications = verifications;
    this.passwords = passwords;
    this.limits = limits;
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
    String hash;
    try {
      hash = passwords.hash(rawPassword);
    } catch (PasswordRefused e) {
      throw new SignUpRefused(e.code(), e.getMessage());
    }

    UUID accountId = Ids.newId();
    transactions.executeWithoutResult(status -> {
      if (!credentials.add(accountId, email, hash)) {
        UUID owner = credentials.byEmail(email).orElseThrow().accountId();
        if (limits.allow(owner, MessageLimits.Type.ALREADY_REGISTERED, clock.instant())) {
          AfterCommit.run(() -> messages.alreadyRegistered(owner, email));
        }
        return;
      }
      events.registered(accountId);
      limits.allow(accountId, MessageLimits.Type.VERIFY_EMAIL, clock.instant()); // the first
      String link = issueVerification(accountId);
      AfterCommit.run(() -> messages.verifyEmail(accountId, email, link));
    });
  }

  /**
   * Sends a new verification link, if the address has an unverified account. The answer is the same
   * whatever the address, so it reveals nothing. Past the limit nothing is sent and the last link
   * keeps working.
   */
  public void resendVerification(String rawEmail) {
    EmailAddress.parse(rawEmail)
        .ifPresent(email ->
            transactions.executeWithoutResult(status ->
                credentials
                    .byEmail(email)
                    .filter(c -> c.verifiedAt() == null)
                    .filter(c ->
                        limits.allow(
                            c.accountId(), MessageLimits.Type.VERIFY_EMAIL, clock.instant()))
                    .ifPresent(c -> {
                      String link = issueVerification(c.accountId());
                      AfterCommit.run(() -> messages.verifyEmail(c.accountId(), c.email(), link));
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
                .use(SecretToken.hash(token), now)
                .map(account -> {
                  credentials.markVerified(account, now);
                  return true;
                })
                .orElse(false)));
  }

  private String issueVerification(UUID accountId) {
    String token = SecretToken.create();
    verifications.replace(
        accountId, SecretToken.hash(token), clock.instant().plus(VERIFICATION_LINK_LIFETIME));
    return links.verifyEmail(token);
  }
}

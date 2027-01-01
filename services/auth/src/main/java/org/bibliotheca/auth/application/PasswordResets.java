package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.SecretToken;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Password reset by email link (ACC-05). The link lasts 30 minutes and works once. A reset ends
 * every session, so whoever knew the old password is signed out. It does not turn two-step sign-in
 * off: a reset proves the mailbox, not the authenticator. The exception is an address nobody had
 * verified yet.
 */
@Service
public class PasswordResets {

  /** How long a reset link works (proposed 2026-12-29). */
  public static final Duration LINK_LIFETIME = Duration.ofMinutes(30);

  private final Credentials credentials;
  private final ResetLinks resets;
  private final NewPasswords passwords;
  private final SessionStore sessions;
  private final SignInFailures failures;
  private final MfaChallenges challenges;
  private final MfaFactors factors;
  private final TrustedDevices devices;
  private final MessageLimits limits;
  private final AccountMessages messages;
  private final AuditTrail audit;
  private final Links links;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public PasswordResets(
      Credentials credentials,
      ResetLinks resets,
      NewPasswords passwords,
      SessionStore sessions,
      SignInFailures failures,
      MfaChallenges challenges,
      MfaFactors factors,
      TrustedDevices devices,
      MessageLimits limits,
      AccountMessages messages,
      AuditTrail audit,
      Links links,
      TransactionTemplate transactions,
      Clock clock) {
    this.credentials = credentials;
    this.resets = resets;
    this.passwords = passwords;
    this.sessions = sessions;
    this.failures = failures;
    this.challenges = challenges;
    this.factors = factors;
    this.devices = devices;
    this.limits = limits;
    this.messages = messages;
    this.audit = audit;
    this.links = links;
    this.transactions = transactions;
    this.clock = clock;
  }

  /**
   * Emails a reset link if the address has an account that is not suspended. The answer is the same
   * whatever the address, so it reveals nothing. Past the limit nothing is sent and the last link
   * keeps working.
   */
  public void sendLink(String rawEmail) {
    EmailAddress.parse(rawEmail)
        .ifPresent(email ->
            transactions.executeWithoutResult(status ->
                credentials
                    .byEmail(email)
                    .filter(c -> c.suspendedAt() == null)
                    .filter(c ->
                        limits.allow(
                            c.accountId(), MessageLimits.Type.RESET_PASSWORD, clock.instant()))
                    .ifPresent(c -> {
                      String token = SecretToken.create();
                      resets.replace(
                          c.accountId(),
                          SecretToken.hash(token),
                          clock.instant().plus(LINK_LIFETIME));
                      String link = links.resetPassword(token);
                      AfterCommit.run(() -> messages.resetPassword(c.accountId(), c.email(), link));
                    })));
  }

  /**
   * Sets a new password with a reset link. The password is checked before the link is used, so a
   * refused password leaves the link working.
   *
   * @return false if the link is unknown, used, expired or replaced
   * @throws PasswordRefused if the new password is not acceptable
   */
  public boolean reset(String token, String rawPassword) {
    if (token == null || token.isBlank() || token.length() > 100) {
      return false;
    }
    String hash = passwords.hash(rawPassword);
    return Boolean.TRUE.equals(
        transactions.execute(status -> {
          Instant now = clock.instant();
          Optional<UUID> account = resets.use(SecretToken.hash(token), now);
          Optional<Credentials.Credential> credential =
              account.flatMap(credentials::byAccount).filter(c -> c.suspendedAt() == null);
          if (credential.isEmpty()) {
            return false;
          }
          Credentials.Credential c = credential.get();
          // Wait for sign-ins under way with the old password, so that what they start is ended
          // below. New ones wait for this to finish, and then need the new password.
          byte[] addressHash = SecretToken.hash(c.email().key());
          failures.lock(addressHash);
          challenges.endAll(c.accountId());
          credentials.changePassword(c.accountId(), hash);
          if (c.verifiedAt() == null) {
            credentials.markVerified(c.accountId(), now); // the link proved the address
            // Nobody had proved it before, so whoever set two-step sign-in up may have signed up
            // with someone else's address. Left on, it would lock the address's owner out.
            factors.remove(c.accountId());
          }
          sessions.endAll(c.accountId(), SessionStore.EndReason.PASSWORD_RESET, now);
          devices.forgetAll(c.accountId());
          failures.clear(addressHash);
          audit.recorded("auth.password.reset", c.accountId());
          AfterCommit.run(() -> messages.passwordChanged(c.accountId(), c.email()));
          return true;
        }));
  }
}

package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.application.SignInRefused.Reason;
import org.bibliotheca.auth.domain.EmailAddress;
import org.bibliotheca.auth.domain.PasswordPolicy;
import org.bibliotheca.auth.domain.SecretToken;
import org.bibliotheca.auth.domain.SessionPolicy;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Sign-in, token refresh and sign-out (ACC-06, docs/SECURITY_AND_PRIVACY.md).
 *
 * <p>Refresh tokens rotate on every use. A token used twice means it was copied: the session ends,
 * so both the thief's and the person's copies stop working, and the person signs in again.
 */
@Service
public class Sessions {

  /** What a client gets: a short access token and a refresh token for the next one. */
  public record Tokens(UUID sessionId, String accessToken, long expiresIn, String refreshToken) {}

  private final Credentials credentials;
  private final SessionStore sessions;
  private final SignInFailures failures;
  private final PasswordHasher hasher;
  private final TokenIssuer tokens;
  private final AccountEvents events;
  private final AccountMessages messages;
  private final SessionPolicy policy;
  private final SignInThrottle throttle;
  private final TransactionTemplate transactions;
  private final Clock clock;

  /** Checked when an address has no account, so a miss takes as long as a wrong password. */
  private final String decoyHash;

  public Sessions(
      Credentials credentials,
      SessionStore sessions,
      SignInFailures failures,
      PasswordHasher hasher,
      TokenIssuer tokens,
      AccountEvents events,
      AccountMessages messages,
      SessionPolicy policy,
      SignInThrottle throttle,
      TransactionTemplate transactions,
      Clock clock) {
    this.credentials = credentials;
    this.sessions = sessions;
    this.failures = failures;
    this.hasher = hasher;
    this.tokens = tokens;
    this.events = events;
    this.messages = messages;
    this.policy = policy;
    this.throttle = throttle;
    this.transactions = transactions;
    this.clock = clock;
    this.decoyHash = hasher.hash(SecretToken.create());
  }

  private sealed interface Outcome {}

  private record Started(Tokens tokens) implements Outcome {}

  private record Refused(SignInRefused refusal) implements Outcome {}

  /**
   * @throws SignInRefused {@code SIGN_IN_FAILED}, {@code SIGN_IN_LOCKED} or {@code
   *     ACCOUNT_SUSPENDED}
   */
  public Tokens signIn(String rawEmail, String rawPassword) {
    Optional<EmailAddress> parsed = EmailAddress.parse(rawEmail);
    if (parsed.isEmpty()
        || rawPassword == null
        || rawPassword.length() > 4 * PasswordPolicy.MAX_LENGTH) {
      throw new SignInRefused(Reason.SIGN_IN_FAILED);
    }
    EmailAddress email = parsed.get();
    String password = PasswordPolicy.normalise(rawPassword);
    byte[] addressHash = SecretToken.hash(email.key()); // the address itself is not kept

    Outcome outcome =
        transactions.execute(status -> {
          Instant now = clock.instant();
          SignInThrottle.Failures before = failures.lock(addressHash);
          if (before.lockedAt(now)) {
            return new Refused(
                new SignInRefused(
                    Reason.SIGN_IN_LOCKED, Duration.between(now, before.lockedUntil())));
          }
          Optional<Credentials.Credential> found = credentials.byEmail(email);
          boolean matches =
              hasher.matches(
                      password, found.map(Credentials.Credential::passwordHash).orElse(decoyHash))
                  && found.isPresent();
          if (!matches) {
            SignInThrottle.AfterFailure after = throttle.fail(before, now);
            failures.save(addressHash, after.failures());
            if (after.justLocked()) {
              found.ifPresent(
                  c -> AfterCommit.run(() -> messages.signInLocked(c.accountId(), c.email())));
            }
            return new Refused(new SignInRefused(Reason.SIGN_IN_FAILED));
          }
          Credentials.Credential credential = found.get();
          failures.clear(addressHash);
          if (credential.suspendedAt() != null) {
            return new Refused(new SignInRefused(Reason.ACCOUNT_SUSPENDED));
          }
          return new Started(start(credential, now));
        });
    return switch (outcome) {
      case Started started -> started.tokens();
      case Refused refused -> throw refused.refusal();
    };
  }

  /**
   * Swaps a refresh token for a new pair. The old refresh token stops working.
   *
   * @throws SignInRefused {@code REFRESH_TOKEN_INVALID}; the person signs in again
   */
  public Tokens refresh(String refreshToken) {
    if (refreshToken == null || refreshToken.isBlank() || refreshToken.length() > 100) {
      throw new SignInRefused(Reason.REFRESH_TOKEN_INVALID);
    }
    byte[] hash = SecretToken.hash(refreshToken);
    Outcome outcome =
        transactions.execute(status -> {
          Instant now = clock.instant();
          Optional<SessionStore.RefreshToken> found = sessions.lockByRefreshToken(hash);
          if (found.isEmpty()) {
            return refusedRefresh();
          }
          SessionStore.Session session = found.get().session();
          if (!session.active() || policy.ended(session.createdAt(), session.lastUsedAt(), now)) {
            return refusedRefresh();
          }
          if (found.get().usedAt() != null) {
            // Used before: someone else has a copy. End the session; this commits.
            sessions.end(session.id(), SessionStore.EndReason.REFRESH_REUSED, now);
            return refusedRefresh();
          }
          Optional<Credentials.Credential> credential = credentials.byAccount(session.accountId());
          if (credential.isEmpty() || credential.get().suspendedAt() != null) {
            return refusedRefresh();
          }
          String next = SecretToken.create();
          sessions.rotate(session.id(), hash, SecretToken.hash(next), now);
          return new Started(
              new Tokens(
                  session.id(),
                  tokens.issue(
                      session.accountId(), session.id(), credential.get().verifiedAt() != null),
                  tokens.lifetimeSeconds(),
                  next));
        });
    return switch (outcome) {
      case Started started -> started.tokens();
      case Refused refused -> throw refused.refusal();
    };
  }

  /**
   * Ends the session. Its access tokens still work until they expire, at most 10 minutes; its
   * refresh token stops at once.
   */
  public void signOut(UUID accountId, UUID sessionId) {
    transactions.executeWithoutResult(status ->
        sessions.endOwned(
            sessionId, accountId, SessionStore.EndReason.SIGNED_OUT, clock.instant()));
  }

  private Tokens start(Credentials.Credential credential, Instant now) {
    UUID sessionId = Ids.newId();
    String refreshToken = SecretToken.create();
    sessions.create(
        new SessionStore.Session(sessionId, credential.accountId(), now, now, null),
        SecretToken.hash(refreshToken));
    events.sessionStarted(credential.accountId(), sessionId);
    return new Tokens(
        sessionId,
        tokens.issue(credential.accountId(), sessionId, credential.verifiedAt() != null),
        tokens.lifetimeSeconds(),
        refreshToken);
  }

  private static Refused refusedRefresh() {
    return new Refused(new SignInRefused(Reason.REFRESH_TOKEN_INVALID));
  }
}

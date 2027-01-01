package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalLong;
import java.util.UUID;
import java.util.function.Predicate;
import org.bibliotheca.auth.application.TwoStepRefused.Reason;
import org.bibliotheca.auth.domain.BackupCodes;
import org.bibliotheca.auth.domain.PasswordPolicy;
import org.bibliotheca.auth.domain.SecretToken;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.bibliotheca.auth.domain.Totp;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Two-step sign-in with an authenticator app and backup codes (ACC-03, ACC-04). Optional for
 * readers; required for staff roles, which role switching checks.
 */
public class TwoStep {

  /** What the person scans or types into their app. Shown once. */
  public record Setup(String secret, String uri) {}

  public record Status(boolean on, int backupCodesLeft) {}

  private final MfaFactors factors;
  private final Credentials credentials;
  private final PasswordHasher hasher;
  private final SessionStore sessions;
  private final TrustedDevices devices;
  private final SignInFailures failures;
  private final SignInThrottle throttle;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;
  private final String issuer;

  public TwoStep(
      MfaFactors factors,
      Credentials credentials,
      PasswordHasher hasher,
      SessionStore sessions,
      TrustedDevices devices,
      SignInFailures failures,
      SignInThrottle throttle,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock,
      String appName) {
    this.factors = factors;
    this.credentials = credentials;
    this.hasher = hasher;
    this.sessions = sessions;
    this.devices = devices;
    this.failures = failures;
    this.throttle = throttle;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
    this.issuer = appName;
  }

  public Status status(UUID accountId) {
    return transactions.execute(
        s -> new Status(factors.on(accountId), factors.backupCodesLeft(accountId)));
  }

  /**
   * Starts set-up: a new secret, which works only once a first code confirms it. Needs the password
   * again (decided 2027-01-01): with a stolen access token alone, someone could otherwise put their
   * own app on the account and lock its owner out.
   *
   * @throws TwoStepRefused {@code PASSWORD_WRONG}, {@code MFA_LOCKED} or {@code MFA_ALREADY_ON}
   */
  public Setup start(UUID accountId, String rawPassword) {
    byte[] secret = Totp.newSecret();
    Optional<TwoStepRefused> refused =
        hasher.whenThereIsRoom(() ->
            transactions.execute(s -> {
              if (factors.lock(accountId).filter(MfaFactors.Factor::on).isPresent()) {
                return Optional.of(new TwoStepRefused(Reason.MFA_ALREADY_ON));
              }
              Optional<TwoStepRefused> wrong =
                  counted(
                      accountId, Reason.PASSWORD_WRONG, now -> passwordIs(accountId, rawPassword));
              if (wrong.isEmpty()) {
                factors.savePending(accountId, secret);
              }
              return wrong;
            }));
    refused.ifPresent(e -> {
      throw e;
    });
    return new Setup(Totp.base32(secret), Totp.uri(secret, issuer));
  }

  private boolean passwordIs(UUID accountId, String raw) {
    if (raw == null || raw.length() > 4 * PasswordPolicy.MAX_LENGTH) {
      return false;
    }
    return credentials
        .byAccount(accountId)
        .filter(c -> hasher.matches(PasswordPolicy.normalise(raw), c.passwordHash()))
        .isPresent();
  }

  /**
   * Turns two-step sign-in on with a first code from the app.
   *
   * @return the backup codes, shown once
   */
  public List<String> confirm(UUID accountId, String code) {
    return transactions.execute(s -> {
      MfaFactors.Factor factor =
          factors.lock(accountId).orElseThrow(() -> new TwoStepRefused(Reason.MFA_NOT_ON));
      if (factor.on()) {
        throw new TwoStepRefused(Reason.MFA_ALREADY_ON);
      }
      Instant now = clock.instant();
      long step =
          Totp.verify(factor.secret(), code, now, -1)
              .orElseThrow(() -> new TwoStepRefused(Reason.MFA_CODE_INVALID));
      factors.confirm(accountId, now, step);
      audit.recorded("auth.mfa.enabled", accountId);
      return newBackupCodes(accountId);
    });
  }

  /**
   * Turns it off; needs a code, so a stolen session alone cannot. Sessions that act for an
   * organisation go back to reader, because staff roles need two-step sign-in (ACC-03).
   */
  public void turnOff(UUID accountId, String code) {
    Optional<TwoStepRefused> refused =
        transactions.execute(s -> {
          Optional<TwoStepRefused> wrong = check(accountId, code);
          if (wrong.isEmpty()) {
            factors.remove(accountId);
            sessions.endTwoStep(accountId);
            devices.forgetAll(accountId);
            audit.recorded("auth.mfa.disabled", accountId);
          }
          return wrong; // thrown after the commit, or the failure would not be counted
        });
    refused.ifPresent(e -> {
      throw e;
    });
  }

  /** New backup codes; the old ones stop working. Needs a code. */
  public List<String> replaceBackupCodes(UUID accountId, String code) {
    List<String> fresh = new ArrayList<>();
    Optional<TwoStepRefused> refused =
        transactions.execute(s -> {
          Optional<TwoStepRefused> wrong = check(accountId, code);
          if (wrong.isEmpty()) {
            audit.recorded("auth.backup-codes.replaced", accountId);
            fresh.addAll(newBackupCodes(accountId));
          }
          return wrong;
        });
    refused.ifPresent(e -> {
      throw e;
    });
    return fresh;
  }

  /**
   * Checks and uses an app code or a backup code, inside the caller's transaction. An app code's
   * step, or a backup code, works once. Wrong codes are counted for the account, wherever they were
   * entered, and too many lock it for a while: 6 digits are too few to allow endless guesses. The
   * caller must commit, or the failure is not counted.
   *
   * @return empty if the code is right, else {@code MFA_CODE_INVALID} or {@code MFA_LOCKED}
   * @throws TwoStepRefused {@code MFA_NOT_ON} if two-step sign-in is off
   */
  Optional<TwoStepRefused> check(UUID accountId, String code) {
    MfaFactors.Factor factor =
        factors
            .lock(accountId)
            .filter(MfaFactors.Factor::on)
            .orElseThrow(() -> new TwoStepRefused(Reason.MFA_NOT_ON));
    return counted(accountId, Reason.MFA_CODE_INVALID, now -> uses(factor, code, now));
  }

  /** Makes one guess, unless too many were wrong, and counts it if it is wrong. */
  private Optional<TwoStepRefused> counted(
      UUID accountId, Reason ifWrong, Predicate<Instant> guess) {
    Instant now = clock.instant();
    byte[] guesses = SecretToken.hash("two-step:" + accountId); // never an address: no "@"
    SignInThrottle.Failures before = failures.lock(guesses);
    if (before.lockedAt(now)) {
      return Optional.of(
          new TwoStepRefused(Reason.MFA_LOCKED, Duration.between(now, before.lockedUntil())));
    }
    if (!guess.test(now)) {
      failures.save(guesses, throttle.fail(before, now).failures());
      return Optional.of(new TwoStepRefused(ifWrong));
    }
    failures.clear(guesses);
    return Optional.empty();
  }

  private boolean uses(MfaFactors.Factor factor, String code, Instant now) {
    UUID accountId = factor.accountId();
    if (BackupCodes.looksLikeOne(code)) {
      return factors.useBackupCode(accountId, BackupCodes.hash(accountId, code), now);
    }
    OptionalLong step = Totp.verify(factor.secret(), code, now, factor.lastUsedStep());
    step.ifPresent(st -> factors.useStep(accountId, st));
    return step.isPresent();
  }

  boolean on(UUID accountId) {
    return factors.on(accountId);
  }

  private List<String> newBackupCodes(UUID accountId) {
    List<String> codes = BackupCodes.create();
    factors.replaceBackupCodes(
        accountId, codes.stream().map(c -> BackupCodes.hash(accountId, c)).toList());
    return codes;
  }
}

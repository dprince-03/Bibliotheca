package org.bibliotheca.auth.application;

import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.OptionalLong;
import java.util.UUID;
import org.bibliotheca.auth.application.TwoStepRefused.Reason;
import org.bibliotheca.auth.domain.BackupCodes;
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
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;
  private final String issuer;

  public TwoStep(
      MfaFactors factors,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock,
      String appName) {
    this.factors = factors;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
    this.issuer = appName;
  }

  public Status status(UUID accountId) {
    return transactions.execute(
        s -> new Status(factors.on(accountId), factors.backupCodesLeft(accountId)));
  }

  /** Starts set-up: a new secret, which works only once a first code confirms it. */
  public Setup start(UUID accountId) {
    byte[] secret = Totp.newSecret();
    transactions.executeWithoutResult(s -> {
      if (factors.lock(accountId).filter(MfaFactors.Factor::on).isPresent()) {
        throw new TwoStepRefused(Reason.MFA_ALREADY_ON);
      }
      factors.savePending(accountId, secret);
    });
    return new Setup(Totp.base32(secret), Totp.uri(secret, issuer));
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

  /** Turns it off; needs a code, so a stolen session alone cannot. */
  public void turnOff(UUID accountId, String code) {
    transactions.executeWithoutResult(s -> {
      if (!check(accountId, code)) {
        throw new TwoStepRefused(Reason.MFA_CODE_INVALID);
      }
      factors.remove(accountId);
      audit.recorded("auth.mfa.disabled", accountId);
    });
  }

  /** New backup codes; the old ones stop working. Needs a code. */
  public List<String> replaceBackupCodes(UUID accountId, String code) {
    return transactions.execute(s -> {
      if (!check(accountId, code)) {
        throw new TwoStepRefused(Reason.MFA_CODE_INVALID);
      }
      audit.recorded("auth.backup-codes.replaced", accountId);
      return newBackupCodes(accountId);
    });
  }

  /**
   * Checks and uses an app code or a backup code, inside the caller's transaction. An app code's
   * step, or a backup code, works once.
   *
   * @throws TwoStepRefused {@code MFA_NOT_ON} if two-step sign-in is off
   */
  boolean check(UUID accountId, String code) {
    MfaFactors.Factor factor =
        factors
            .lock(accountId)
            .filter(MfaFactors.Factor::on)
            .orElseThrow(() -> new TwoStepRefused(Reason.MFA_NOT_ON));
    Instant now = clock.instant();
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

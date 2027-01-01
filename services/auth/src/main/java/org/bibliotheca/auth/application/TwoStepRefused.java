package org.bibliotheca.auth.application;

import java.time.Duration;

/** A two-step sign-in change the person can fix. The code is stable for clients. */
public final class TwoStepRefused extends RuntimeException {

  public enum Reason {
    /** The password asked for before set-up is wrong. */
    PASSWORD_WRONG,
    /** The app or backup code is wrong, or was already used. */
    MFA_CODE_INVALID,
    /** Two-step sign-in is already on. */
    MFA_ALREADY_ON,
    /** Two-step sign-in is off, or set-up was never started. */
    MFA_NOT_ON,
    /**
     * Too many wrong codes or passwords for this account; try again after {@link #retryAfter()}.
     */
    MFA_LOCKED
  }

  private final Reason reason;
  private final Duration retryAfter;

  public TwoStepRefused(Reason reason) {
    this(reason, null);
  }

  public TwoStepRefused(Reason reason, Duration retryAfter) {
    super(reason.name(), null, false, false);
    this.reason = reason;
    this.retryAfter = retryAfter;
  }

  /** Set only for {@link Reason#MFA_LOCKED}. */
  public Duration retryAfter() {
    return retryAfter;
  }

  public Reason reason() {
    return reason;
  }
}

package org.bibliotheca.auth.application;

/** A two-step sign-in change the person can fix. The code is stable for clients. */
public final class TwoStepRefused extends RuntimeException {

  public enum Reason {
    /** The app or backup code is wrong, or was already used. */
    MFA_CODE_INVALID,
    /** Two-step sign-in is already on. */
    MFA_ALREADY_ON,
    /** Two-step sign-in is off, or set-up was never started. */
    MFA_NOT_ON
  }

  private final Reason reason;

  public TwoStepRefused(Reason reason) {
    super(reason.name(), null, false, false);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}

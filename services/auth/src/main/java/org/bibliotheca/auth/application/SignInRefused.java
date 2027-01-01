package org.bibliotheca.auth.application;

import java.time.Duration;

/** A sign-in or token refresh that was refused. The code is stable for clients (docs/API.md). */
public final class SignInRefused extends RuntimeException {

  public enum Reason {
    /** Wrong address or password; the same for both, so neither is confirmed. */
    SIGN_IN_FAILED,
    /** Too many failures for this address; try again after {@link #retryAfter()}. */
    SIGN_IN_LOCKED,
    ACCOUNT_SUSPENDED,
    /** Unknown, used, ended or expired refresh token: sign in again. */
    REFRESH_TOKEN_INVALID,
    /** The two-step challenge expired, was used, or had too many wrong codes: sign in again. */
    MFA_CHALLENGE_INVALID,
    /** A wrong app or backup code; the challenge can be tried again. */
    MFA_CODE_INVALID,
    /** Too many wrong codes for this account; try again after {@link #retryAfter()}. */
    MFA_LOCKED
  }

  private final Reason reason;
  private final Duration retryAfter;

  public SignInRefused(Reason reason) {
    this(reason, null);
  }

  public SignInRefused(Reason reason, Duration retryAfter) {
    super(reason.name(), null, false, false);
    this.reason = reason;
    this.retryAfter = retryAfter;
  }

  public Reason reason() {
    return reason;
  }

  /** Set only for {@link Reason#SIGN_IN_LOCKED} and {@link Reason#MFA_LOCKED}. */
  public Duration retryAfter() {
    return retryAfter;
  }
}

package org.bibliotheca.auth.application;

/** A tenant the session cannot switch to. The code is stable for clients. */
public final class SwitchRefused extends RuntimeException {

  public enum Reason {
    /** The person holds no role in that tenant. */
    NO_ROLE_IN_TENANT,
    /** Tenant roles are staff roles: the session must have passed two-step sign-in (ACC-03). */
    TWO_STEP_REQUIRED,
    /** The session has ended. */
    SESSION_ENDED
  }

  private final Reason reason;

  public SwitchRefused(Reason reason) {
    super(reason.name(), null, false, false);
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}

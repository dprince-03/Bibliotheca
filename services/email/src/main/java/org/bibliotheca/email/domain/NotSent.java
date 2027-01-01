package org.bibliotheca.email.domain;

/** An email did not go out. Carries a code, never the address or what the mail server said. */
public final class NotSent extends RuntimeException {

  public enum Reason {
    /** The mail server will never take this address. */
    ADDRESS_REFUSED(false),
    /** The mail server will never take this email, such as one from an unverified domain. */
    EMAIL_REFUSED(true),
    /** The mail server is down, busy or not letting us in. */
    PROVIDER_UNAVAILABLE(true),
    /** A bug in the sender or here: no such template, or a link missing. */
    JOB_INVALID(true),
    /** Anything else. */
    UNEXPECTED(true);

    private final boolean fixable;

    Reason(boolean fixable) {
      this.fixable = fixable;
    }

    /** Whether sending the same job again could work once staff fix something. */
    public boolean fixable() {
      return fixable;
    }

    /** Whether trying again by itself could work. */
    public boolean temporary() {
      return this == PROVIDER_UNAVAILABLE || this == UNEXPECTED;
    }
  }

  private final Reason reason;

  public NotSent(Reason reason) {
    super(reason.name());
    this.reason = reason;
  }

  public Reason reason() {
    return reason;
  }
}

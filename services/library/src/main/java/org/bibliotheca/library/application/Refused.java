package org.bibliotheca.library.application;

/** Something the caller asked for and cannot have. The code is stable for clients. */
public final class Refused extends RuntimeException {

  /** What kind of no it is; the api layer picks the HTTP status. */
  public enum Kind {
    FORBIDDEN,
    NOT_FOUND,
    /** Its state does not allow this. */
    CONFLICT,
    /** Someone changed it since the caller read it. */
    STALE,
    /** A business rule says no. */
    RULE,
    TOO_MANY,
    UNAVAILABLE
  }

  private final Kind kind;
  private final String code;

  public Refused(Kind kind, String code, String message) {
    super(message, null, false, false); // expected: no stack trace
    this.kind = kind;
    this.code = code;
  }

  public static Refused notFound() {
    return new Refused(Kind.NOT_FOUND, "NOT_FOUND", "There is no such thing, or not for you.");
  }

  public static Refused stale() {
    return new Refused(
        Kind.STALE, "PRECONDITION_FAILED", "It changed since you read it. Read it again.");
  }

  public Kind kind() {
    return kind;
  }

  public String code() {
    return code;
  }
}

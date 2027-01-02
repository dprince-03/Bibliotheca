package org.bibliotheca.platform.rules;

import org.bibliotheca.platform.problem.ProblemException;

/** Something the caller asked for and cannot have. The code is stable for clients. */
public final class Refused extends ProblemException {

  /** What kind of no it is. */
  public enum Kind {
    FORBIDDEN(403, "Forbidden"),
    NOT_FOUND(404, "Not found"),
    /** Its state does not allow this. */
    CONFLICT(409, "Conflict"),
    /** Someone changed it since the caller read it. */
    STALE(412, "Precondition failed"),
    /** A business rule says no. */
    RULE(422, "Not allowed by a rule"),
    TOO_MANY(429, "Too many requests"),
    /** Another service did not answer. */
    UNAVAILABLE(503, "Service unavailable");

    private final int status;
    private final String title;

    Kind(int status, String title) {
      this.status = status;
      this.title = title;
    }
  }

  private final Kind kind;

  public Refused(Kind kind, String code, String message) {
    super(kind.status, code, kind.title, message);
    this.kind = kind;
  }

  public Kind kind() {
    return kind;
  }

  public static Refused forbidden() {
    return new Refused(Kind.FORBIDDEN, "FORBIDDEN", "Your role here does not allow this.");
  }

  /** One answer for what is not there and what is not theirs. */
  public static Refused notFound() {
    return new Refused(Kind.NOT_FOUND, "NOT_FOUND", "There is no such thing, or not for you.");
  }

  public static Refused stale() {
    return new Refused(
        Kind.STALE, "PRECONDITION_FAILED", "It changed since you read it. Read it again.");
  }

  public static Refused conflict(String code, String message) {
    return new Refused(Kind.CONFLICT, code, message);
  }

  public static Refused rule(String code, String message) {
    return new Refused(Kind.RULE, code, message);
  }

  public static Refused unavailable(String code, String message) {
    return new Refused(Kind.UNAVAILABLE, code, message);
  }
}

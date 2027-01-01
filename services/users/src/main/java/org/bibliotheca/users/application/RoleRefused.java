package org.bibliotheca.users.application;

/** A change to who works somewhere that is not allowed. The code is stable for clients. */
public final class RoleRefused extends RuntimeException {

  public enum Kind {
    INVALID,
    FORBIDDEN,
    NOT_FOUND,
    CONFLICT
  }

  private final Kind kind;
  private final String code;

  public RoleRefused(Kind kind, String code, String message) {
    super(message, null, false, false);
    this.kind = kind;
    this.code = code;
  }

  public Kind kind() {
    return kind;
  }

  public String code() {
    return code;
  }
}

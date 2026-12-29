package org.bibliotheca.auth.application;

/** A new password that is not acceptable. The code is stable for clients. */
public final class PasswordRefused extends RuntimeException {

  private final String code;

  public PasswordRefused(String code, String message) {
    super(message, null, false, false);
    this.code = code;
  }

  public String code() {
    return code;
  }
}

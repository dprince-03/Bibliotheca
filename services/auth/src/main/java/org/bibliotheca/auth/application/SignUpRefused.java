package org.bibliotheca.auth.application;

/** Sign-up input the person can fix. The code is stable for clients (docs/API.md). */
public final class SignUpRefused extends RuntimeException {

  private final String code;

  public SignUpRefused(String code, String message) {
    super(message, null, false, false);
    this.code = code;
  }

  public String code() {
    return code;
  }
}

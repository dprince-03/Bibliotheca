package org.bibliotheca.library.domain;

/** A value that breaks a rule. The message is shown to the caller, so it never quotes the value. */
public class InvalidValue extends RuntimeException {

  private final String code;

  public InvalidValue(String code, String message) {
    super(message, null, false, false); // expected: no stack trace
    this.code = code;
  }

  public String code() {
    return code;
  }
}

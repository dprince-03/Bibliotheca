package org.bibliotheca.platform.rules;

import org.bibliotheca.platform.problem.ProblemException;

/** A value that breaks a rule: 400. The message is shown, so it never quotes the value. */
public final class InvalidValue extends ProblemException {

  public InvalidValue(String code, String message) {
    super(400, code, "Not a valid value", message);
  }

  /** For a value that has no code of its own. */
  public static InvalidValue of(String message) {
    return new InvalidValue("VALIDATION_FAILED", message);
  }

  /** What a request must have. */
  public static <T> T needed(T value, String field) {
    if (value == null) {
      throw of(field + " is needed.");
    }
    return value;
  }
}

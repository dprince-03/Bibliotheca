package org.bibliotheca.platform.problem;

import java.util.regex.Pattern;

/**
 * An error the caller can act on, answered as RFC 9457 problem details (docs/API.md). Map domain
 * exceptions to this in the service's {@code api} layer.
 *
 * <p>The detail is shown to the caller: never put personal data or internal details in it.
 */
public class ProblemException extends RuntimeException {

  private static final Pattern CODE = Pattern.compile("[A-Z][A-Z0-9]*(_[A-Z0-9]+)*");

  private final int status;
  private final String code;
  private final String title;

  /**
   * @param status the HTTP status, 400 to 599
   * @param code stable and machine-readable, such as {@code LOAN_LIMIT_REACHED}
   * @param title short and the same for every occurrence, such as "Loan limit reached"
   * @param detail this occurrence, such as "This member already has 5 books on loan."
   */
  public ProblemException(int status, String code, String title, String detail) {
    super(detail, null, false, false); // expected errors: no stack trace
    if (status < 400 || status > 599) {
      throw new IllegalArgumentException("status must be 400 to 599: " + status);
    }
    if (code == null || !CODE.matcher(code).matches()) {
      throw new IllegalArgumentException("code must be UPPER_SNAKE_CASE: " + code);
    }
    this.status = status;
    this.code = code;
    this.title = title;
  }

  public int status() {
    return status;
  }

  public String code() {
    return code;
  }

  public String title() {
    return title;
  }

  public String detail() {
    return getMessage();
  }
}

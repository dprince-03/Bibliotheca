package org.bibliotheca.auth.domain;

import java.text.Normalizer;
import java.util.Optional;

/**
 * What a new password must be (docs/SECURITY_AND_PRIVACY.md). Length only, as NIST SP 800-63B
 * advises: no rules about digits or symbols, which make passwords weaker in practice. The
 * breached-password check runs after this one.
 */
public final class PasswordPolicy {

  public static final int MIN_LENGTH = 10;

  /** Long enough for any passphrase; bounds the hashing work one request can cause. */
  public static final int MAX_LENGTH = 128;

  /** Why a password was refused; the code goes to the client, never the password. */
  public enum Problem {
    PASSWORD_TOO_SHORT,
    PASSWORD_TOO_LONG
  }

  private PasswordPolicy() {}

  /**
   * The same password typed on different keyboards can be different code points (such as a composed
   * or decomposed "é"). NFKC makes them one, before checking and before hashing. Half of a
   * surrogate pair, which is no character and which no keyboard sends, becomes U+FFFD: it cannot be
   * hashed.
   */
  public static String normalise(String password) {
    String whole = password.replaceAll("\\p{Cs}", "\uFFFD");
    return Normalizer.normalize(whole, Normalizer.Form.NFKC);
  }

  /** Length in characters as people count them (code points), not UTF-16 units. */
  public static Optional<Problem> check(String password) {
    if (password != null && password.length() > 4 * MAX_LENGTH) {
      return Optional.of(Problem.PASSWORD_TOO_LONG); // not worth normalising
    }
    String normalised = normalise(password == null ? "" : password);
    int length = normalised.codePointCount(0, normalised.length());
    if (length < MIN_LENGTH) {
      return Optional.of(Problem.PASSWORD_TOO_SHORT);
    }
    if (length > MAX_LENGTH) {
      return Optional.of(Problem.PASSWORD_TOO_LONG);
    }
    return Optional.empty();
  }
}

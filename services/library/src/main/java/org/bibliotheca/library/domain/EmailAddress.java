package org.bibliotheca.library.domain;

import java.util.Locale;
import java.util.regex.Pattern;

/** The address an invitation goes to. Passed on, never stored (ADR 0023). */
public record EmailAddress(String value) {

  /** The same rule as auth's, so nobody is invited who could not sign up. */
  private static final String NOT = "@\\s\\p{Cc}\\p{Cf}\\p{Cs}\\p{Zl}\\p{Zp}<>()\\[\\]\\\\,;:\"";

  private static final Pattern SHAPE =
      Pattern.compile("[^" + NOT + "]{1,64}@[^" + NOT + ".]+(\\.[^" + NOT + ".]+)+");

  public EmailAddress {
    value = value == null ? "" : value.strip();
    if (value.length() > 254 || !SHAPE.matcher(value).matches()) {
      throw new InvalidValue("EMAIL_INVALID", "That is not an email address.");
    }
  }

  /** The same for two addresses that differ only in case. */
  public String key() {
    return value.toLowerCase(Locale.ROOT);
  }

  /** Enough for the person who typed it to recognise it. */
  public String hint() {
    int at = value.indexOf('@');
    return value.substring(0, value.offsetByCodePoints(0, 1)) + "•••" + value.substring(at);
  }

  @Override
  public String toString() {
    return "EmailAddress[redacted]"; // never in a log by accident (CLAUDE.md, rule 7)
  }
}

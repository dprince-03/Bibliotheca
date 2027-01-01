package org.bibliotheca.auth.domain;

import java.util.Locale;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * An email address as a person typed it, trimmed. Two addresses that differ only in case are the
 * same account: {@link #key()} is what must be unique.
 */
public record EmailAddress(String value) {

  /**
   * What no part of an address may hold: control, invisible and broken characters, and those that
   * end or separate addresses in an email's headers.
   */
  private static final String NOT = "@\\s\\p{Cc}\\p{Cf}\\p{Cs}\\p{Zl}\\p{Zp}<>()\\[\\]\\\\,;:\"";

  /** Otherwise deliberately loose: the verification email is the real check. */
  private static final Pattern SHAPE =
      Pattern.compile("[^" + NOT + "]{1,64}@[^" + NOT + ".]+(\\.[^" + NOT + ".]+)+");

  public static Optional<EmailAddress> parse(String raw) {
    if (raw == null) {
      return Optional.empty();
    }
    String value = raw.strip();
    return value.length() <= 254 && SHAPE.matcher(value).matches()
        ? Optional.of(new EmailAddress(value))
        : Optional.empty();
  }

  public String key() {
    return value.toLowerCase(Locale.ROOT);
  }

  @Override
  public String toString() {
    return "EmailAddress[redacted]"; // never in a log by accident (CLAUDE.md, rule 7)
  }
}

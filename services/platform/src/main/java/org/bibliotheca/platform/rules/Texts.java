package org.bibliotheca.platform.rules;

import java.util.regex.Pattern;

/** Checks for text that people type and others read. */
public final class Texts {

  /**
   * Control characters, halves of a character, line breaks, and the characters that turn text
   * around. Text with one of those can make the words next to it read as something else.
   */
  private static final Pattern UNSAFE =
      Pattern.compile("[\\p{Cc}\\p{Cs}\\p{Zl}\\p{Zp}\\x{202A}-\\x{202E}\\x{2066}-\\x{2069}]");

  private static final Pattern VISIBLE = Pattern.compile("[^\\p{C}\\p{Z}]");

  private Texts() {}

  /** Trimmed text on one line, 1 to {@code max} characters. */
  public static String line(String raw, int max, String code, String what) {
    return check(raw, max, code, what, false);
  }

  /** As {@link #line}, but line breaks are allowed. */
  public static String lines(String raw, int max, String code, String what) {
    return check(raw, max, code, what, true);
  }

  private static String check(String raw, int max, String code, String what, boolean breaks) {
    String text = raw == null ? "" : raw.strip();
    String judged = breaks ? text.replace("\r\n", " ").replace('\n', ' ') : text;
    if (text.codePointCount(0, text.length()) > max
        || !VISIBLE.matcher(judged).find()
        || UNSAFE.matcher(judged).find()) {
      throw new InvalidValue(
          code, what + " needs 1 to " + max + " characters that people can see.");
    }
    return text;
  }

  /** As {@link #line}, or null when nothing was sent. */
  public static String lineOrNull(String raw, int max, String code, String what) {
    return raw == null ? null : line(raw, max, code, what);
  }

  /** As {@link #lines}, or null when nothing was sent. */
  public static String linesOrNull(String raw, int max, String code, String what) {
    return raw == null ? null : lines(raw, max, code, what);
  }
}

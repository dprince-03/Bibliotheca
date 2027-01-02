package org.bibliotheca.books.domain;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.MissingResourceException;
import java.util.Optional;
import org.bibliotheca.platform.rules.InvalidValue;

/** Language codes (ISO 639): two letters where there are two, otherwise three. */
public final class Languages {

  /** Three-letter codes to two. Library records use older codes for some languages. */
  private static final Map<String, String> SHORT = new HashMap<>();

  static {
    Arrays.stream(Locale.getISOLanguages())
        .filter(code -> code.length() == 2)
        .forEach(code -> {
          try {
            SHORT.put(Locale.of(code).getISO3Language(), code);
          } catch (MissingResourceException e) {
            // no three-letter code to map
          }
        });
    String[] older = {
      "alb sq", "arm hy", "baq eu", "bur my", "chi zh", "cze cs", "dut nl", "fre fr", "geo ka",
      "ger de", "gre el", "ice is", "mac mk", "mao mi", "may ms", "per fa", "rum ro", "slo sk",
      "tib bo", "wel cy"
    };
    for (String pair : older) {
      SHORT.put(pair.substring(0, 3), pair.substring(4));
    }
  }

  private Languages() {}

  /** The code people send. One spelling per language, so that filters find every book. */
  static String check(String code) {
    boolean known =
        code.length() == 2
            ? SHORT.containsValue(code)
            : code.matches("[a-z]{3}") && !SHORT.containsKey(code);
    if (!known) {
      throw new InvalidValue(
          "LANGUAGE_INVALID", "language must be an ISO 639 code, such as en or yo.");
    }
    return code;
  }

  /** A code from a library record, as this service writes it; empty when it is not one. */
  public static Optional<String> fromRecord(String code) {
    if (code == null || !code.matches("[a-z]{3}")) {
      return Optional.empty();
    }
    return Optional.of(SHORT.getOrDefault(code, code));
  }
}

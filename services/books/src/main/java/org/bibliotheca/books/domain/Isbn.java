package org.bibliotheca.books.domain;

import org.bibliotheca.platform.rules.InvalidValue;

/**
 * An ISBN as its 13 digits. ISBN-10, hyphens and spaces are taken and turned into that, so one
 * format has one spelling.
 */
public record Isbn(String digits) {

  public Isbn {
    if (!valid13(digits)) {
      throw invalid();
    }
  }

  public static Isbn of(String raw) {
    if (raw == null || raw.length() > 40) {
      throw invalid();
    }
    String s = raw.replace("-", "").replace(" ", "");
    return new Isbn(valid10(s) ? from10(s) : s);
  }

  private static boolean valid13(String s) {
    return s != null && s.matches("97[89][0-9]{10}") && check13(s) == s.charAt(12) - '0';
  }

  private static boolean valid10(String s) {
    if (!s.matches("[0-9]{9}[0-9Xx]")) {
      return false;
    }
    int sum = 0;
    for (int i = 0; i < 10; i++) {
      char c = s.charAt(i);
      sum += (10 - i) * (Character.isDigit(c) ? c - '0' : 10);
    }
    return sum % 11 == 0;
  }

  private static String from10(String s) {
    String twelve = "978" + s.substring(0, 9);
    return twelve + check13(twelve);
  }

  /** The thirteenth digit that the first twelve ask for. */
  private static int check13(String s) {
    int sum = 0;
    for (int i = 0; i < 12; i++) {
      sum += (s.charAt(i) - '0') * (i % 2 == 0 ? 1 : 3);
    }
    return (10 - sum % 10) % 10;
  }

  private static InvalidValue invalid() {
    return new InvalidValue("ISBN_INVALID", "That is not an ISBN. Check the digits.");
  }
}

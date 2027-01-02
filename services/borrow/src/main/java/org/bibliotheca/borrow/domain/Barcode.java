package org.bibliotheca.borrow.domain;

import java.util.regex.Pattern;
import org.bibliotheca.platform.rules.InvalidValue;

/** What a scanner reads from a label: printable ASCII, as Code 128 and Code 39 hold. */
public record Barcode(String value) {

  private static final Pattern VALID = Pattern.compile("[!-~]([ -~]{0,62}[!-~])?");

  public Barcode {
    value = value == null ? "" : value.strip();
    if (!VALID.matcher(value).matches()) {
      throw new InvalidValue(
          "BARCODE_INVALID", "A barcode has 1 to 64 letters, digits and plain symbols.");
    }
  }
}

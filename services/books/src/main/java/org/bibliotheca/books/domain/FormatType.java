package org.bibliotheca.books.domain;

import org.bibliotheca.platform.rules.Codes;

/** What a reader holds or opens (BOK-02). */
public enum FormatType {
  PRINT,
  EBOOK,
  AUDIOBOOK,
  VIDEO;

  public static FormatType of(String code) {
    return Codes.parse(FormatType.class, code, "FORMAT_INVALID", "format");
  }

  public String code() {
    return Codes.of(this);
  }
}

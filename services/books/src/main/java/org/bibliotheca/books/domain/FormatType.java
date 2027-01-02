package org.bibliotheca.books.domain;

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

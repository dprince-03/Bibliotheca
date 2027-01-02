package org.bibliotheca.books.domain;

import org.bibliotheca.platform.rules.Codes;

/** Where a book stands (BOK-08). */
public enum BookStatus {
  DRAFT,
  IN_REVIEW,
  CHANGES_NEEDED,
  PUBLISHED,
  HIDDEN,
  WITHDRAWN;

  public static BookStatus of(String code) {
    return Codes.parse(BookStatus.class, code, "VALIDATION_FAILED", "status");
  }

  public String code() {
    return Codes.of(this);
  }
}

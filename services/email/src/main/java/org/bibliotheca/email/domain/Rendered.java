package org.bibliotheca.email.domain;

/** An email's words, as plain text and as HTML. */
public record Rendered(String subject, String text, String html) {

  /** The words may hold a secret link. */
  @Override
  public String toString() {
    return "Rendered[subject=" + subject + "]";
  }
}

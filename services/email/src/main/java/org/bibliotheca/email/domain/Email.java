package org.bibliotheca.email.domain;

import java.util.UUID;

/**
 * An email to send.
 *
 * @param id the same for a repeat of the same email, so it is sent once
 * @param template a code such as {@code verify_email}
 * @param language a BCP 47 tag
 * @param link a secret link, or null
 */
public record Email(
    UUID id, UUID accountId, String to, String template, String language, String link) {

  /** The address and the link stay out of logs. */
  @Override
  public String toString() {
    return "Email[id=" + id + ", template=" + template + "]";
  }
}

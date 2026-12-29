package org.bibliotheca.users.domain;

import java.util.Optional;
import java.util.regex.Pattern;

/**
 * What a person tells us about themselves. Every field is optional; each is checked here, and again
 * by the database.
 *
 * @param displayName how others see them, 1 to 80 characters
 * @param language a BCP 47 tag, such as {@code en} or {@code pt-BR}
 * @param country an ISO 3166-1 alpha-2 code, such as {@code NG}
 */
public record Profile(String displayName, String language, String country) {

  public static final Profile EMPTY = new Profile(null, null, null);
  public static final int DISPLAY_NAME_MAX = 80;

  private static final Pattern LANGUAGE = Pattern.compile("[a-z]{2,3}(-[A-Za-z0-9]{2,8})*");
  private static final Pattern COUNTRY = Pattern.compile("[A-Z]{2}");

  /** The first problem with the profile, as a stable code, if there is one. */
  public Optional<String> problem() {
    if (displayName != null) {
      int length = displayName.codePointCount(0, displayName.length());
      if (displayName.isBlank() || length > DISPLAY_NAME_MAX) {
        return Optional.of("DISPLAY_NAME_INVALID");
      }
      if (displayName.chars().anyMatch(Character::isISOControl)) {
        return Optional.of("DISPLAY_NAME_INVALID");
      }
    }
    if (language != null && !LANGUAGE.matcher(language).matches()) {
      return Optional.of("LANGUAGE_INVALID");
    }
    if (country != null && !COUNTRY.matcher(country).matches()) {
      return Optional.of("COUNTRY_INVALID");
    }
    return Optional.empty();
  }

  /** Trims the display name; a blank one becomes no name. */
  public static String cleanName(String raw) {
    if (raw == null) {
      return null;
    }
    String trimmed = raw.strip();
    return trimmed.isEmpty() ? null : trimmed;
  }
}

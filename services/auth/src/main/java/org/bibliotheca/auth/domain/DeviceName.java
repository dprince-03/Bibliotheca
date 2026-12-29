package org.bibliotheca.auth.domain;

import java.util.Optional;

/**
 * The name a client app gives its device, such as "Firefox on Linux", shown in the person's list of
 * sessions (ACC-06). The app chooses it; auth keeps no IP address or raw user agent.
 */
public final class DeviceName {

  public static final int MAX_LENGTH = 60;

  private DeviceName() {}

  /**
   * Control characters removed, spaces squeezed, cut to 60 code points; empty if nothing is left.
   */
  public static Optional<String> clean(String raw) {
    if (raw == null) {
      return Optional.empty();
    }
    String cleaned = raw.replaceAll("\\p{Cntrl}", " ").replaceAll("\\s+", " ").strip();
    if (cleaned.codePointCount(0, cleaned.length()) > MAX_LENGTH) {
      cleaned = cleaned.substring(0, cleaned.offsetByCodePoints(0, MAX_LENGTH)).strip();
    }
    return cleaned.isEmpty() ? Optional.empty() : Optional.of(cleaned);
  }
}

package org.bibliotheca.users.domain;

import java.util.Set;

/**
 * Settings that follow the person to every device: low-data mode (RD-10) and how books look
 * (RD-03).
 */
public record Preferences(
    boolean lowDataMode,
    String theme,
    String textSize,
    boolean dyslexiaFont,
    boolean reduceMotion) {

  public static final Set<String> THEMES = Set.of("system", "light", "dark", "sepia");
  public static final Set<String> TEXT_SIZES = Set.of("small", "medium", "large", "extra_large");

  // After the sets: the constructor checks against them.
  public static final Preferences DEFAULT =
      new Preferences(false, "system", "medium", false, false);

  public Preferences {
    if (!THEMES.contains(theme)) {
      throw new IllegalArgumentException("THEME_INVALID");
    }
    if (!TEXT_SIZES.contains(textSize)) {
      throw new IllegalArgumentException("TEXT_SIZE_INVALID");
    }
  }
}

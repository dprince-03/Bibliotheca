package org.bibliotheca.books.domain;

import java.util.List;
import java.util.TreeSet;
import org.bibliotheca.platform.rules.Codes;
import org.bibliotheca.platform.rules.Texts;

/** What helps or harms a reader with a disability (BOK-03). */
public record Accessibility(List<String> features, List<String> hazards, String summary) {

  /** What the book offers. */
  enum Feature {
    SCREEN_READER,
    ADJUSTABLE_TEXT,
    IMAGE_DESCRIPTIONS,
    LARGE_PRINT,
    BRAILLE,
    DYSLEXIA_FRIENDLY,
    CAPTIONS,
    AUDIO_DESCRIPTION,
    SIGN_LANGUAGE,
    TRANSCRIPT
  }

  /** What may harm some readers. */
  enum Hazard {
    FLASHING,
    MOTION,
    SOUND
  }

  static final String PROBLEM = "ACCESSIBILITY_INVALID";

  public Accessibility {
    features = codes(Feature.class, features, "An accessibility feature");
    hazards = codes(Hazard.class, hazards, "A hazard");
    summary = summary == null ? null : Texts.lines(summary, 1000, PROBLEM, "The summary");
  }

  public static Accessibility unknown() {
    return new Accessibility(List.of(), List.of(), null);
  }

  private static <E extends Enum<E>> List<String> codes(
      Class<E> type, List<String> given, String what) {
    TreeSet<String> sorted = new TreeSet<>();
    if (given != null) {
      given.forEach(code -> sorted.add(Codes.of(Codes.parse(type, code, PROBLEM, what))));
    }
    return List.copyOf(sorted);
  }
}

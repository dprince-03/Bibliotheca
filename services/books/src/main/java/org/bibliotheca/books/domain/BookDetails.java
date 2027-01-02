package org.bibliotheca.books.domain;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.rules.InvalidValue;
import org.bibliotheca.platform.rules.Texts;

/**
 * What a catalogue says about a book. Only the title must be there from the start; {@link #missing}
 * says what publishing needs besides.
 */
public record BookDetails(
    String title,
    String subtitle,
    String language,
    String description,
    Integer ageRating,
    List<String> subjects,
    List<Contributor> contributors,
    List<BookFormat> formats,
    Rights rights,
    Accessibility accessibility) {

  public static final int MAX_TITLE = 300;
  public static final int MAX_SUBJECTS = 20;
  public static final int MAX_SUBJECT = 60;
  public static final int MAX_CONTRIBUTORS = 50;
  static final int MAX_FORMATS = 10;
  private static final Set<Integer> AGES = Set.of(0, 7, 12, 16, 18);

  public BookDetails {
    title = Texts.line(title, MAX_TITLE, "TITLE_INVALID", "title");
    subtitle =
        subtitle == null ? null : Texts.line(subtitle, MAX_TITLE, "TITLE_INVALID", "subtitle");
    language = language == null ? null : Languages.check(language);
    description =
        description == null
            ? null
            : Texts.lines(description, 5000, "DESCRIPTION_INVALID", "description");
    if (ageRating != null && !AGES.contains(ageRating)) {
      throw new InvalidValue("AGE_RATING_INVALID", "age_rating must be 0, 7, 12, 16 or 18.");
    }
    subjects = subjects(subjects);
    contributors = contributors == null ? List.of() : List.copyOf(contributors);
    if (contributors.size() > MAX_CONTRIBUTORS) {
      throw new InvalidValue(
          "CONTRIBUTORS_INVALID", "A book has at most " + MAX_CONTRIBUTORS + " contributors.");
    }
    formats = formats(formats);
    rights = rights == null ? Rights.everywhere() : rights;
    accessibility = accessibility == null ? Accessibility.unknown() : accessibility;
  }

  /** What is still needed before readers may see it, by field name. */
  public List<String> missing() {
    List<String> missing = new ArrayList<>();
    if (language == null) {
      missing.add("language");
    }
    if (ageRating == null) {
      missing.add("age_rating");
    }
    if (formats.isEmpty()) {
      missing.add("formats");
    }
    return missing;
  }

  private static List<String> subjects(List<String> given) {
    Set<String> kept = new LinkedHashSet<>();
    if (given != null) {
      given.forEach(s -> kept.add(Texts.line(s, MAX_SUBJECT, "SUBJECTS_INVALID", "A subject")));
    }
    if (kept.size() > MAX_SUBJECTS) {
      throw new InvalidValue(
          "SUBJECTS_INVALID", "A book has at most " + MAX_SUBJECTS + " subjects.");
    }
    return List.copyOf(kept);
  }

  private static List<BookFormat> formats(List<BookFormat> given) {
    List<BookFormat> formats = given == null ? List.of() : List.copyOf(given);
    if (formats.size() > MAX_FORMATS) {
      throw new InvalidValue("FORMATS_INVALID", "A book has at most " + MAX_FORMATS + " formats.");
    }
    Set<UUID> ids = new HashSet<>();
    Set<Isbn> isbns = new HashSet<>();
    for (BookFormat f : formats) {
      if ((f.id() != null && !ids.add(f.id())) || (f.isbn() != null && !isbns.add(f.isbn()))) {
        throw new InvalidValue("FORMATS_INVALID", "Two formats have the same ID or ISBN.");
      }
    }
    return formats;
  }
}

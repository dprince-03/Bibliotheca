package org.bibliotheca.books.api;

import java.time.Instant;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import org.bibliotheca.books.application.BookStore.SavedBook;
import org.bibliotheca.books.domain.Accessibility;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.BookFormat;
import org.bibliotheca.books.domain.Contributor;
import org.bibliotheca.books.domain.FormatType;
import org.bibliotheca.books.domain.Isbn;
import org.bibliotheca.books.domain.Rights;
import org.bibliotheca.platform.rules.InvalidValue;

/** Books as JSON. */
final class BookBodies {

  private BookBodies() {}

  record FormatBody(UUID id, String format, String isbn) {

    BookFormat toFormat() {
      return new BookFormat(id, FormatType.of(format), isbn == null ? null : Isbn.of(isbn));
    }

    static FormatBody of(BookFormat f) {
      return new FormatBody(f.id(), f.type().code(), f.isbn() == null ? null : f.isbn().digits());
    }
  }

  record ContributorBody(String name, String role) {

    static ContributorBody of(Contributor c) {
      return new ContributorBody(c.name(), c.role().code());
    }
  }

  record RightsBody(Boolean publicDomain, List<String> territories) {

    static RightsBody of(Rights r) {
      return new RightsBody(r.publicDomain(), r.territories());
    }
  }

  record AccessibilityBody(List<String> features, List<String> hazards, String summary) {

    static AccessibilityBody of(Accessibility a) {
      return new AccessibilityBody(a.features(), a.hazards(), a.summary());
    }
  }

  record BookForm(
      String title,
      String subtitle,
      String language,
      String description,
      Integer ageRating,
      List<String> subjects,
      List<ContributorBody> contributors,
      List<FormatBody> formats,
      RightsBody rights,
      AccessibilityBody accessibility) {

    BookDetails details() {
      return new BookDetails(
          title,
          subtitle,
          language,
          description,
          ageRating,
          subjects,
          each(contributors, "CONTRIBUTORS_INVALID").stream()
              .map(c -> new Contributor(c.name(), Contributor.Role.of(c.role())))
              .toList(),
          each(formats, "FORMATS_INVALID").stream().map(FormatBody::toFormat).toList(),
          rights == null
              ? null
              : new Rights(Boolean.TRUE.equals(rights.publicDomain()), rights.territories()),
          accessibility == null
              ? null
              : new Accessibility(
                  accessibility.features(), accessibility.hazards(), accessibility.summary()));
    }

    /** What is known of a book that is not saved. */
    static BookForm of(BookDetails d) {
      return new BookForm(
          d.title(),
          d.subtitle(),
          d.language(),
          d.description(),
          d.ageRating(),
          d.subjects(),
          d.contributors().stream().map(ContributorBody::of).toList(),
          d.formats().stream().map(FormatBody::of).toList(),
          RightsBody.of(d.rights()),
          AccessibilityBody.of(d.accessibility()));
    }

    private static <T> List<T> each(List<T> given, String code) {
      if (given == null) {
        return List.of();
      }
      if (given.stream().anyMatch(Objects::isNull)) {
        throw new InvalidValue(code, "A list has an empty entry.");
      }
      return given;
    }
  }

  record BookBody(
      UUID id,
      UUID tenantId,
      String status,
      Instant publishedAt,
      String title,
      String subtitle,
      String language,
      String description,
      Integer ageRating,
      List<String> subjects,
      List<ContributorBody> contributors,
      List<FormatBody> formats,
      RightsBody rights,
      AccessibilityBody accessibility) {

    static BookBody of(SavedBook b) {
      BookForm f = BookForm.of(b.details());
      return new BookBody(
          b.id(),
          b.tenantId(),
          b.status().code(),
          b.publishedAt(),
          f.title(),
          f.subtitle(),
          f.language(),
          f.description(),
          f.ageRating(),
          f.subjects(),
          f.contributors(),
          f.formats(),
          f.rights(),
          f.accessibility());
    }
  }
}

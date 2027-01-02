package org.bibliotheca.books.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.BookFormat;
import org.bibliotheca.books.domain.BookStatus;
import org.bibliotheca.books.domain.Isbn;

/** The books of every catalogue, as far as the transaction may see them. */
public interface BookStore {

  /**
   * @param publishedAt the first time, or null
   */
  record SavedBook(
      UUID id,
      UUID tenantId,
      BookDetails details,
      BookStatus status,
      Instant publishedAt,
      int version) {}

  /** What a list asks for; null means any. */
  record Filter(BookStatus status, Isbn isbn, String titlePart) {}

  /** Newest first. */
  List<SavedBook> list(UUID tenantId, Filter filter, UUID beforeOrNull, int limit);

  Optional<SavedBook> find(UUID id);

  /** As {@link #find}, for the tenant's own book, which nobody else may change until the end. */
  Optional<SavedBook> lock(UUID tenantId, UUID id);

  /** A draft. */
  void create(UUID tenantId, UUID id, BookDetails details, List<BookFormat> formats);

  /** Replaces everything it says; the version goes up. */
  void replace(UUID tenantId, UUID id, BookDetails details, List<BookFormat> formats);

  void status(UUID tenantId, UUID id, BookStatus status, Instant now);

  void delete(UUID tenantId, UUID id);
}

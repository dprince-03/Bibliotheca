package org.bibliotheca.books.application;

import java.time.Clock;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.bibliotheca.books.application.BookStore.Filter;
import org.bibliotheca.books.application.BookStore.SavedBook;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.BookFormat;
import org.bibliotheca.books.domain.BookStatus;
import org.bibliotheca.platform.ids.Ids;
import org.bibliotheca.platform.rules.InvalidValue;
import org.bibliotheca.platform.rules.Refused;
import org.bibliotheca.platform.security.Person;
import org.bibliotheca.platform.tenancy.Scope;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * An organisation's catalogue, and the pages readers see of it (BOK-01 to BOK-04, BOK-08, BOK-09).
 */
@Service
public class Books {

  private final BookStore store;
  private final BookEvents events;
  private final Scope scopes;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Books(
      BookStore store,
      BookEvents events,
      Scope scopes,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.events = events;
    this.scopes = scopes;
    this.transactions = transactions;
    this.clock = clock;
  }

  /** The staff's own catalogue, in any status. */
  public List<SavedBook> own(Person staff, Filter filter, UUID before, int limit) {
    staff.as(Roles.STAFF);
    return transactions.execute(status -> store.list(staff.tenantId(), filter, before, limit));
  }

  /** What anyone may see of an organisation's catalogue. */
  public List<SavedBook> published(UUID tenantId, Filter filter, UUID before, int limit) {
    return transactions.execute(status -> {
      scopes.open("public");
      Filter shown = new Filter(BookStatus.PUBLISHED, filter.isbn(), filter.titlePart());
      return store.list(tenantId, shown, before, limit);
    });
  }

  /** A published book, or any book of the caller's own organisation. */
  public SavedBook get(UUID id) {
    return transactions.execute(status -> {
      scopes.open("public");
      return store.find(id).orElseThrow(Refused::notFound);
    });
  }

  /** Any book, for another service that lends, sells or opens it. */
  public SavedBook forService(UUID id) {
    return transactions.execute(status -> {
      scopes.open("service");
      return store.find(id).orElseThrow(Refused::notFound);
    });
  }

  public SavedBook create(Person staff, BookDetails details) {
    staff.as(Roles.CATALOGUERS);
    List<BookFormat> formats = numbered(details, List.of(), false);
    return unique(() -> {
      UUID id = Ids.newId();
      store.create(staff.tenantId(), id, details, formats);
      return lock(staff, id);
    });
  }

  public SavedBook replace(Person staff, UUID id, int version, BookDetails details) {
    staff.as(Roles.CATALOGUERS);
    return unique(() -> {
      SavedBook book = lock(staff, id);
      if (book.version() != version) {
        throw Refused.stale();
      }
      if (book.status() == BookStatus.IN_REVIEW) {
        throw Refused.conflict("BOOK_IN_REVIEW", "It is being reviewed. Wait for the answer.");
      }
      boolean seen = book.publishedAt() != null;
      if (seen) {
        requireComplete(details);
      }
      store.replace(
          staff.tenantId(), id, details, numbered(details, book.details().formats(), seen));
      SavedBook changed = lock(staff, id);
      if (changed.status() == BookStatus.PUBLISHED) {
        events.published(changed);
      }
      return changed;
    });
  }

  /** Shows a draft to readers, or a withdrawn book again. */
  public SavedBook publish(Person staff, UUID id) {
    staff.as(Roles.CATALOGUERS);
    return transactions.execute(status -> {
      SavedBook book = lock(staff, id);
      switch (book.status()) {
        case PUBLISHED -> {
          return book;
        }
        case DRAFT, WITHDRAWN -> requireComplete(book.details());
        default ->
            throw Refused.conflict(
                "BOOK_NOT_PUBLISHABLE", "A book in this status cannot be published.");
      }
      store.status(staff.tenantId(), id, BookStatus.PUBLISHED, clock.instant());
      SavedBook published = lock(staff, id);
      events.published(published);
      return published;
    });
  }

  /** No new loans or sales; what people already have stays theirs (BOK-09). */
  public SavedBook withdraw(Person staff, UUID id) {
    staff.as(Roles.CATALOGUERS);
    return transactions.execute(status -> {
      SavedBook book = lock(staff, id);
      if (book.status() == BookStatus.WITHDRAWN) {
        return book;
      }
      if (book.status() != BookStatus.PUBLISHED) {
        throw Refused.conflict("BOOK_NOT_PUBLISHED", "Only a published book can be withdrawn.");
      }
      store.status(staff.tenantId(), id, BookStatus.WITHDRAWN, clock.instant());
      SavedBook withdrawn = lock(staff, id);
      events.withdrawn(withdrawn);
      return withdrawn;
    });
  }

  /** Only a draft: loans, purchases and reading progress point at anything readers saw. */
  public void delete(Person staff, UUID id) {
    staff.as(Roles.CATALOGUERS);
    transactions.executeWithoutResult(status -> {
      if (lock(staff, id).status() != BookStatus.DRAFT) {
        throw Refused.conflict(
            "BOOK_NOT_DRAFT", "Only a draft can be deleted. Withdraw it instead.");
      }
      store.delete(staff.tenantId(), id);
    });
  }

  private SavedBook lock(Person staff, UUID id) {
    return store.lock(staff.tenantId(), id).orElseThrow(Refused::notFound);
  }

  private static void requireComplete(BookDetails details) {
    List<String> missing = details.missing();
    if (!missing.isEmpty()) {
      throw Refused.rule(
          "BOOK_INCOMPLETE", "Readers need this first: " + String.join(", ", missing) + ".");
    }
  }

  /**
   * The formats with their IDs: kept ones keep theirs, new ones get one. Copies, licences and loans
   * point at a format, so once readers saw the book none can go or become another type.
   */
  private static List<BookFormat> numbered(
      BookDetails details, List<BookFormat> saved, boolean seen) {
    Map<UUID, BookFormat> before = new HashMap<>();
    saved.forEach(f -> before.put(f.id(), f));
    Set<UUID> kept = new HashSet<>();
    List<BookFormat> formats =
        details.formats().stream()
            .map(f -> {
              if (f.id() == null) {
                return new BookFormat(Ids.newId(), f.type(), f.isbn());
              }
              BookFormat old = before.get(f.id());
              if (old == null) {
                throw new InvalidValue("FORMATS_INVALID", "A format's ID is not of this book.");
              }
              if (!seen || old.type() == f.type()) {
                kept.add(f.id());
              }
              return f;
            })
            .toList();
    if (seen && !kept.containsAll(before.keySet())) {
      throw Refused.rule(
          "FORMAT_IN_USE", "A published format cannot be removed or change its type.");
    }
    return formats;
  }

  private SavedBook unique(Supplier<SavedBook> change) {
    try {
      return transactions.execute(status -> change.get());
    } catch (DuplicateKeyException e) {
      throw Refused.conflict(
          "ISBN_IN_CATALOGUE", "Your catalogue already has a book with this ISBN.");
    }
  }
}

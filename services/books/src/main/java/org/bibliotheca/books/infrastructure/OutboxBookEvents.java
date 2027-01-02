package org.bibliotheca.books.infrastructure;

import bibliotheca.books.v1.Events.BookPublished;
import bibliotheca.books.v1.Events.BookWithdrawn;
import org.bibliotheca.books.application.BookEvents;
import org.bibliotheca.books.application.BookStore.SavedBook;
import org.bibliotheca.platform.outbox.Outbox;
import org.springframework.stereotype.Component;

/**
 * Keyed by book, so one book's events of one kind stay in order. Kafka does not order one topic
 * against another, so each event carries the book's version.
 */
@Component
class OutboxBookEvents implements BookEvents {

  static final String PUBLISHED = "books.book.published.v1";
  static final String WITHDRAWN = "books.book.withdrawn.v1";

  private final Outbox outbox;
  private final Envelopes envelopes;

  OutboxBookEvents(Outbox outbox, Envelopes envelopes) {
    this.outbox = outbox;
    this.envelopes = envelopes;
  }

  @Override
  public void published(SavedBook book) {
    BookPublished event =
        BookPublished.newBuilder()
            .setEnvelope(envelopes.next(book.tenantId()))
            .setBookId(book.id().toString())
            .setTenantId(book.tenantId().toString())
            .setVersion(book.version())
            .build();
    outbox.add(PUBLISHED, book.id().toString(), event.toByteArray());
  }

  @Override
  public void withdrawn(SavedBook book) {
    BookWithdrawn event =
        BookWithdrawn.newBuilder()
            .setEnvelope(envelopes.next(book.tenantId()))
            .setBookId(book.id().toString())
            .setTenantId(book.tenantId().toString())
            .setVersion(book.version())
            .build();
    outbox.add(WITHDRAWN, book.id().toString(), event.toByteArray());
  }
}

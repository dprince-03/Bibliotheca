package org.bibliotheca.books.application;

import org.bibliotheca.books.application.BookStore.SavedBook;

/** What books tells other services. Call inside the change's transaction. */
public interface BookEvents {

  /** Readers may see it, or may see something new about it. */
  void published(SavedBook book);

  void withdrawn(SavedBook book);
}

package org.bibliotheca.books.application;

import java.util.Optional;
import org.bibliotheca.books.domain.BookDetails;
import org.bibliotheca.books.domain.Isbn;

/** A catalogue of the world's books, to save typing (BOK-04). */
public interface IsbnLookup {

  /** It did not answer, or not in time. */
  final class Unavailable extends Exception {
    public Unavailable() {
      super(null, null, false, false); // expected: no stack trace
    }
  }

  /** What it knows, for a person to check; empty when it does not know the ISBN. */
  Optional<BookDetails> find(Isbn isbn) throws Unavailable;
}

package org.bibliotheca.books.api;

import java.util.UUID;
import org.bibliotheca.books.api.BookBodies.BookBody;
import org.bibliotheca.books.application.Books;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

/** For other services, with a service token. Books in any status: the caller reads it. */
@RestController
class InternalBooksController {

  private final Books books;

  InternalBooksController(Books books) {
    this.books = books;
  }

  @GetMapping("/v1/internal/books/{id}")
  BookBody get(@PathVariable UUID id) {
    return BookBody.of(books.forService(id));
  }
}

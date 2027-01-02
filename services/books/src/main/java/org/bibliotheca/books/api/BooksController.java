package org.bibliotheca.books.api;

import java.net.URI;
import java.util.UUID;
import org.bibliotheca.books.api.BookBodies.BookBody;
import org.bibliotheca.books.api.BookBodies.BookForm;
import org.bibliotheca.books.application.BookStore.Filter;
import org.bibliotheca.books.application.BookStore.SavedBook;
import org.bibliotheca.books.application.Books;
import org.bibliotheca.books.domain.BookStatus;
import org.bibliotheca.books.domain.Isbn;
import org.bibliotheca.platform.rules.InvalidValue;
import org.bibliotheca.platform.security.Person;
import org.bibliotheca.platform.web.Page;
import org.bibliotheca.platform.web.Web;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Catalogues. Reading is public for published books, so the path asks for no token: every change
 * goes through {@link Person#of}, which does.
 */
@RestController
@RequestMapping("/v1/books")
class BooksController {

  private final Books books;

  BooksController(Books books) {
    this.books = books;
  }

  /** With tenant_id, what readers see of that catalogue; without, the staff's own. */
  @GetMapping
  Page<BookBody> list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(name = "tenant_id", required = false) UUID tenantId,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String isbn,
      @RequestParam(required = false) String title,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Web.limit(limit);
    if (title != null && (title.isBlank() || title.length() > 100 || title.indexOf('\0') >= 0)) {
      throw new InvalidValue("VALIDATION_FAILED", "title needs 1 to 100 characters.");
    }
    if (tenantId != null && status != null) {
      throw new InvalidValue(
          "VALIDATION_FAILED", "status is for your own catalogue, without tenant_id.");
    }
    Filter filter =
        new Filter(
            status == null ? null : BookStatus.of(status),
            isbn == null ? null : Isbn.of(isbn),
            title == null ? null : title.strip());
    UUID before = Web.idCursor(cursor);
    return Page.of(
        tenantId == null
            ? books.own(Person.of(token), filter, before, limit + 1)
            : books.published(tenantId, filter, before, limit + 1),
        limit,
        BookBody::of,
        b -> b.id().toString());
  }

  @PostMapping
  ResponseEntity<BookBody> create(@AuthenticationPrincipal Jwt token, @RequestBody BookForm body) {
    SavedBook made = books.create(Person.of(token), body.details());
    return ResponseEntity.created(URI.create("/v1/books/" + made.id()))
        .eTag(Web.etag(made.version()))
        .body(BookBody.of(made));
  }

  @GetMapping("/{id}")
  ResponseEntity<BookBody> get(@PathVariable UUID id) {
    return answer(books.get(id));
  }

  @PutMapping("/{id}")
  ResponseEntity<BookBody> replace(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @RequestHeader(name = "If-Match", required = false) String ifMatch,
      @RequestBody BookForm body) {
    return answer(books.replace(Person.of(token), id, Web.ifMatch(ifMatch), body.details()));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    books.delete(Person.of(token), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/publication")
  ResponseEntity<BookBody> publish(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return answer(books.publish(Person.of(token), id));
  }

  @PostMapping("/{id}/withdrawal")
  ResponseEntity<BookBody> withdraw(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return answer(books.withdraw(Person.of(token), id));
  }

  private static ResponseEntity<BookBody> answer(SavedBook book) {
    return ResponseEntity.ok().eTag(Web.etag(book.version())).body(BookBody.of(book));
  }
}

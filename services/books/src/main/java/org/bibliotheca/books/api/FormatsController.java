package org.bibliotheca.books.api;

import org.bibliotheca.books.api.BookBodies.BookForm;
import org.bibliotheca.books.application.IsbnLookup;
import org.bibliotheca.books.application.Roles;
import org.bibliotheca.books.domain.Isbn;
import org.bibliotheca.platform.rules.Refused;
import org.bibliotheca.platform.rules.Refused.Kind;
import org.bibliotheca.platform.security.Person;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Filling in a book from its ISBN (BOK-04). Nothing is saved: staff check it and send it on. */
@RestController
@RequestMapping("/v1/formats")
class FormatsController {

  private final IsbnLookup lookup;

  FormatsController(IsbnLookup lookup) {
    this.lookup = lookup;
  }

  @GetMapping("/{isbn}/suggestion")
  BookForm suggest(@AuthenticationPrincipal Jwt token, @PathVariable String isbn) {
    Person.of(token).as(Roles.CATALOGUERS);
    try {
      return lookup
          .find(Isbn.of(isbn))
          .map(BookForm::of)
          .orElseThrow(() ->
              new Refused(Kind.NOT_FOUND, "ISBN_NOT_FOUND", "Nothing is known of it. Type it in."));
    } catch (IsbnLookup.Unavailable e) {
      throw new Refused(
          Kind.UNAVAILABLE, "LOOKUP_UNAVAILABLE", "The look-up did not answer. Type it in.");
    }
  }
}

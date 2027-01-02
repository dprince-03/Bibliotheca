package org.bibliotheca.borrow.api;

import static org.bibliotheca.platform.rules.InvalidValue.needed;

import java.net.URI;
import java.util.UUID;
import org.bibliotheca.borrow.application.Copies;
import org.bibliotheca.borrow.application.CopyStore.Copy;
import org.bibliotheca.borrow.application.CopyStore.Filter;
import org.bibliotheca.borrow.domain.Barcode;
import org.bibliotheca.borrow.domain.CopyStatus;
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

/** The copies of the organisation in the token (BOK-05). */
@RestController
@RequestMapping("/v1/copies")
class CopiesController {

  record NewCopy(UUID bookId, UUID branchId, String barcode) {}

  record CopyForm(UUID branchId, String barcode, String status) {}

  record CopyBody(UUID id, UUID bookId, UUID branchId, String barcode, String status) {

    static CopyBody of(Copy c) {
      return new CopyBody(c.id(), c.bookId(), c.branchId(), c.barcode().value(), c.status().code());
    }
  }

  private final Copies copies;

  CopiesController(Copies copies) {
    this.copies = copies;
  }

  @GetMapping
  Page<CopyBody> list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(name = "book_id", required = false) UUID bookId,
      @RequestParam(name = "branch_id", required = false) UUID branchId,
      @RequestParam(required = false) String status,
      @RequestParam(required = false) String barcode,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Web.limit(limit);
    Filter filter =
        new Filter(
            bookId,
            branchId,
            status == null ? null : CopyStatus.of(status),
            barcode == null ? null : new Barcode(barcode));
    return Page.of(
        copies.list(Person.of(token), filter, Web.idCursor(cursor), limit + 1),
        limit,
        CopyBody::of,
        c -> c.id().toString());
  }

  @PostMapping
  ResponseEntity<CopyBody> add(@AuthenticationPrincipal Jwt token, @RequestBody NewCopy body) {
    Copy made =
        copies.add(
            Person.of(token),
            needed(body.bookId(), "book_id"),
            needed(body.branchId(), "branch_id"),
            new Barcode(body.barcode()));
    return ResponseEntity.created(URI.create("/v1/copies/" + made.id()))
        .eTag(Web.etag(made.version()))
        .body(CopyBody.of(made));
  }

  @GetMapping("/{id}")
  ResponseEntity<CopyBody> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return answer(copies.get(Person.of(token), id));
  }

  @PutMapping("/{id}")
  ResponseEntity<CopyBody> replace(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @RequestHeader(name = "If-Match", required = false) String ifMatch,
      @RequestBody CopyForm body) {
    return answer(
        copies.replace(
            Person.of(token),
            id,
            Web.ifMatch(ifMatch),
            needed(body.branchId(), "branch_id"),
            new Barcode(body.barcode()),
            CopyStatus.of(body.status())));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> remove(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    copies.remove(Person.of(token), id);
    return ResponseEntity.noContent().build();
  }

  private static ResponseEntity<CopyBody> answer(Copy copy) {
    return ResponseEntity.ok().eTag(Web.etag(copy.version())).body(CopyBody.of(copy));
  }
}

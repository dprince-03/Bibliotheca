package org.bibliotheca.library.api;

import java.net.URI;
import java.util.UUID;
import org.bibliotheca.library.api.BranchBodies.BranchBody;
import org.bibliotheca.library.api.BranchBodies.BranchForm;
import org.bibliotheca.library.api.Http.Page;
import org.bibliotheca.library.application.BranchStore.Versioned;
import org.bibliotheca.library.application.Branches;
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

/** The branches of the organisation in the token (LIB-07). */
@RestController
@RequestMapping("/v1/branches")
class BranchesController {

  private final Branches branches;

  BranchesController(Branches branches) {
    this.branches = branches;
  }

  @GetMapping
  Page<BranchBody> list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Http.limit(limit, Http.MAX_LIMIT);
    return Page.of(
        branches.list(Http.staff(token), Http.idCursor(cursor), limit + 1),
        limit,
        BranchBody::of,
        b -> b.id().toString());
  }

  @PostMapping
  ResponseEntity<BranchBody> create(
      @AuthenticationPrincipal Jwt token, @RequestBody BranchForm body) {
    Versioned made = branches.create(Http.staff(token), body.details());
    return ResponseEntity.created(URI.create("/v1/branches/" + made.branch().id()))
        .eTag(Http.etag(made.version()))
        .body(BranchBody.of(made.branch()));
  }

  @GetMapping("/{id}")
  ResponseEntity<BranchBody> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return answer(branches.get(Http.staff(token), id));
  }

  @PutMapping("/{id}")
  ResponseEntity<BranchBody> replace(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @RequestHeader(name = "If-Match", required = false) String ifMatch,
      @RequestBody BranchForm body) {
    return answer(branches.replace(Http.staff(token), id, Http.ifMatch(ifMatch), body.details()));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> close(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    branches.close(Http.staff(token), id);
    return ResponseEntity.noContent().build();
  }

  private static ResponseEntity<BranchBody> answer(Versioned found) {
    return ResponseEntity.ok().eTag(Http.etag(found.version())).body(BranchBody.of(found.branch()));
  }
}

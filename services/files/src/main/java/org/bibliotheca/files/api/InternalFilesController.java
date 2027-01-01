package org.bibliotheca.files.api;

import java.util.UUID;
import org.bibliotheca.files.application.Claims;
import org.bibliotheca.files.application.StoredFile;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** For owning services only, with a service token. The gateway routes nothing here. */
@RestController
@RequestMapping("/v1/internal/files/{id}")
class InternalFilesController {

  record Claim(UUID accountId) {}

  record FileBody(UUID id, String purpose, String contentType, long sizeBytes) {}

  private final Claims claims;

  InternalFilesController(Claims claims) {
    this.claims = claims;
  }

  /** The token's subject is the calling service, which auth has checked. */
  @PutMapping("/claim")
  FileBody claim(
      @AuthenticationPrincipal Jwt token, @PathVariable UUID id, @RequestBody Claim body) {
    if (body.accountId() == null) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid request", "account_id is required.");
    }
    StoredFile f = claims.claim(token.getSubject(), id, body.accountId());
    return new FileBody(f.id(), f.purpose().code(), f.contentType(), f.sizeBytes());
  }

  @DeleteMapping
  ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    claims.delete(token.getSubject(), id);
    return ResponseEntity.noContent().build();
  }
}

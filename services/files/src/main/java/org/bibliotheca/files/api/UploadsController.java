package org.bibliotheca.files.api;

import java.net.URI;
import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.files.application.StoredFile;
import org.bibliotheca.files.application.Uploads;
import org.bibliotheca.files.application.Uploads.Ticket;
import org.bibliotheca.files.domain.Purpose;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** A person's uploads (contracts/openapi/files). */
@RestController
@RequestMapping("/v1/uploads")
class UploadsController {

  record NewUpload(String purpose, String contentType, Long sizeBytes) {}

  record TicketBody(
      UUID id, String method, URI url, Map<String, String> headers, Instant expiresAt) {

    @Override
    public String toString() {
      return "TicketBody[id=" + id + "]"; // the link is a secret
    }
  }

  record UploadBody(
      UUID id,
      String purpose,
      String contentType,
      long sizeBytes,
      String status,
      String reasonCode,
      Instant createdAt) {

    static UploadBody of(StoredFile f) {
      return new UploadBody(
          f.id(),
          f.purpose().code(),
          f.contentType(),
          f.sizeBytes(),
          f.status().code(),
          f.reasonCode(),
          f.createdAt());
    }
  }

  private final Uploads uploads;

  UploadsController(Uploads uploads) {
    this.uploads = uploads;
  }

  @PostMapping
  ResponseEntity<TicketBody> create(
      @AuthenticationPrincipal Jwt token, @RequestBody NewUpload body) {
    Ticket t =
        uploads.create(
            TokenClaims.accountId(token),
            TokenClaims.tenantId(token).orElse(null),
            Purpose.parse(body.purpose()),
            body.contentType(),
            body.sizeBytes() == null ? 0 : body.sizeBytes());
    return ResponseEntity.created(URI.create("/v1/uploads/" + t.file().id()))
        .cacheControl(CacheControl.noStore())
        .body(
            new TicketBody(
                t.file().id(),
                "PUT",
                t.link().url(),
                t.link().headers(),
                t.file().uploadExpiresAt()));
  }

  @GetMapping("/{id}")
  UploadBody get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return UploadBody.of(uploads.get(TokenClaims.accountId(token), id));
  }

  @PostMapping("/{id}/completion")
  UploadBody complete(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return UploadBody.of(uploads.complete(TokenClaims.accountId(token), id));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    uploads.delete(TokenClaims.accountId(token), id);
    return ResponseEntity.noContent().build();
  }
}

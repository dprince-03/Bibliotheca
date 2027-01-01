package org.bibliotheca.files.api;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.files.application.Downloads;
import org.bibliotheca.files.application.Downloads.Download;
import org.bibliotheca.files.application.FileOwners.Asker;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/** Download links (contracts/openapi/files). */
@RestController
class LinksController {

  record LinkBody(URI url, Instant expiresAt, String contentType, long sizeBytes) {

    @Override
    public String toString() {
      return "LinkBody[redacted]"; // the link is a secret
    }
  }

  private final Downloads downloads;

  LinksController(Downloads downloads) {
    this.downloads = downloads;
  }

  @PostMapping("/v1/files/{id}/links")
  ResponseEntity<LinkBody> create(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    List<String> roles = token.getClaimAsStringList("roles");
    Download d =
        downloads.link(
            new Asker(
                TokenClaims.accountId(token),
                TokenClaims.tenantId(token).orElse(null),
                roles == null ? Set.of() : Set.copyOf(roles)),
            id);
    return ResponseEntity.status(HttpStatus.CREATED)
        .cacheControl(CacheControl.noStore())
        .body(
            new LinkBody(
                d.link().url(), d.expiresAt(), d.file().contentType(), d.file().sizeBytes()));
  }
}

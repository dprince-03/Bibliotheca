package org.bibliotheca.library.api;

import java.net.URI;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;
import org.bibliotheca.library.api.Http.Page;
import org.bibliotheca.library.application.InvitationStore.Invitation;
import org.bibliotheca.library.application.Invitations;
import org.bibliotheca.library.application.Invitations.Offer;
import org.bibliotheca.library.domain.EmailAddress;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Invitations to work for the organisation in the token, and accepting one (ACC-09). */
@RestController
@RequestMapping("/v1/staff-invitations")
class StaffInvitationsController {

  record NewInvitation(String email, String role) {

    @Override
    public String toString() {
      return "NewInvitation[redacted]"; // never in a log by accident (CLAUDE.md, rule 7)
    }
  }

  /** In the body, never a path or query, so the secret stays out of logs. */
  record InvitationToken(String token) {

    @Override
    public String toString() {
      return "InvitationToken[redacted]";
    }
  }

  record InvitationBody(
      UUID id,
      String emailHint,
      String role,
      String status,
      Instant createdAt,
      Instant expiresAt) {}

  private final Invitations invitations;

  StaffInvitationsController(Invitations invitations) {
    this.invitations = invitations;
  }

  @GetMapping
  Page<InvitationBody> list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Http.limit(limit, Http.MAX_LIMIT);
    return Page.of(
        invitations.list(Http.staff(token), Http.idCursor(cursor), limit + 1),
        limit,
        this::body,
        i -> i.id().toString());
  }

  @PostMapping
  ResponseEntity<InvitationBody> invite(
      @AuthenticationPrincipal Jwt token, @RequestBody NewInvitation body) {
    Invitation sent =
        invitations.invite(Http.staff(token), new EmailAddress(body.email()), body.role());
    return ResponseEntity.created(URI.create("/v1/staff-invitations/" + sent.id()))
        .body(body(sent));
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> revoke(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    invitations.revoke(Http.staff(token), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/previews")
  Offer preview(@RequestBody InvitationToken body) {
    return invitations.preview(body.token());
  }

  @PostMapping("/acceptances")
  Offer accept(@AuthenticationPrincipal Jwt token, @RequestBody InvitationToken body) {
    return invitations.accept(
        TokenClaims.accountId(token), Http.emailVerified(token), body.token());
  }

  private InvitationBody body(Invitation i) {
    return new InvitationBody(
        i.id(),
        i.emailHint(),
        i.role(),
        invitations.status(i).name().toLowerCase(Locale.ROOT),
        i.createdAt(),
        i.expiresAt());
  }
}

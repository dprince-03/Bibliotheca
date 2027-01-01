package org.bibliotheca.users.api;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.problem.Problems;
import org.bibliotheca.platform.security.TokenClaims;
import org.bibliotheca.users.application.RoleGrants.Grant;
import org.bibliotheca.users.application.RoleRefused;
import org.bibliotheca.users.application.StaffRoles;
import org.bibliotheca.users.application.StaffRoles.Staff;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** Who works in the organisation the token is switched to, and where the person works. */
@RestController
class RoleGrantsController {

  private static final int MAX_PAGE = 200;

  record NewGrant(UUID accountId, String role) {}

  record GrantBody(
      UUID id, UUID tenantId, UUID accountId, String displayName, String role, Instant grantedAt) {

    static GrantBody of(Grant g) {
      return new GrantBody(
          g.id(), g.tenantId(), g.accountId(), g.displayName(), g.role(), g.grantedAt());
    }
  }

  record Page(List<GrantBody> items, String nextCursor) {}

  private final StaffRoles roles;

  RoleGrantsController(StaffRoles roles) {
    this.roles = roles;
  }

  @GetMapping("/v1/role-grants")
  Page list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) UUID cursor,
      @RequestParam(defaultValue = "50") int limit) {
    if (limit < 1 || limit > MAX_PAGE) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid request", "limit is 1 to " + MAX_PAGE + ".");
    }
    List<Grant> found = roles.in(staff(token), cursor, limit + 1);
    boolean more = found.size() > limit;
    List<GrantBody> items = found.stream().limit(limit).map(GrantBody::of).toList();
    return new Page(items, more ? items.getLast().id().toString() : null);
  }

  @PostMapping("/v1/role-grants")
  ResponseEntity<GrantBody> give(@AuthenticationPrincipal Jwt token, @RequestBody NewGrant body) {
    if (body.accountId() == null || body.role() == null) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid request", "account_id and role are required.");
    }
    Grant made = roles.give(staff(token), body.accountId(), body.role());
    return ResponseEntity.created(URI.create("/v1/role-grants/" + made.id()))
        .body(GrantBody.of(made));
  }

  @DeleteMapping("/v1/role-grants/{id}")
  ResponseEntity<Void> revoke(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    roles.revoke(staff(token), id);
    return ResponseEntity.noContent().build();
  }

  @GetMapping("/v1/me/role-grants")
  Page mine(@AuthenticationPrincipal Jwt token) {
    return new Page(
        roles.mine(TokenClaims.accountId(token)).stream().map(GrantBody::of).toList(), null);
  }

  @ExceptionHandler(RoleRefused.class)
  ResponseEntity<ProblemDetail> refused(RoleRefused e, HttpServletRequest request) {
    HttpStatus status =
        switch (e.kind()) {
          case INVALID -> HttpStatus.BAD_REQUEST;
          case FORBIDDEN -> HttpStatus.FORBIDDEN;
          case NOT_FOUND -> HttpStatus.NOT_FOUND;
          case CONFLICT -> HttpStatus.CONFLICT;
        };
    ProblemDetail problem =
        Problems.create(status, e.code(), status.getReasonPhrase(), e.getMessage());
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  private static Staff staff(Jwt token) {
    List<String> held = token.getClaimAsStringList("roles");
    return new Staff(
        TokenClaims.accountId(token),
        TokenClaims.tenantId(token).orElse(null),
        held == null ? Set.of() : Set.copyOf(held));
  }
}

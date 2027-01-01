package org.bibliotheca.library.api;

import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.time.DateTimeException;
import java.time.Instant;
import java.util.Base64;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.bibliotheca.library.api.BranchBodies.BranchBody;
import org.bibliotheca.library.api.BranchBodies.BranchForm;
import org.bibliotheca.library.api.Http.Page;
import org.bibliotheca.library.application.ApplicationStore.Decided;
import org.bibliotheca.library.application.ApplicationStore.Full;
import org.bibliotheca.library.application.ApplicationStore.QueuePosition;
import org.bibliotheca.library.application.ApplicationStore.Summary;
import org.bibliotheca.library.application.Applications;
import org.bibliotheca.library.domain.BranchDetails;
import org.bibliotheca.library.domain.Decision;
import org.bibliotheca.library.domain.Registration;
import org.bibliotheca.library.domain.TenantStatus;
import org.bibliotheca.library.domain.TenantType;
import org.bibliotheca.platform.security.TokenClaims;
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

/** Registering a library or school, and platform staff's queue (contracts/openapi/library). */
@RestController
@RequestMapping("/v1/applications")
class ApplicationsController {

  record NewApplication(
      String type,
      String name,
      String country,
      List<BranchForm> branches,
      List<UUID> documentFileIds) {}

  record ApplicationForm(
      String name, String country, List<BranchForm> branches, List<UUID> documentFileIds) {}

  record NewDecision(String decision, String reasonCode, String reason) {}

  record DecisionBody(String decision, String reasonCode, String reason, Instant decidedAt) {

    static DecisionBody of(Decided d) {
      return d == null
          ? null
          : new DecisionBody(
              d.decision().outcome().code(),
              d.decision().reasonCode(),
              d.decision().reason(),
              d.at());
    }
  }

  record SummaryBody(
      UUID id,
      UUID tenantId,
      String type,
      String name,
      String country,
      String status,
      Instant createdAt,
      Instant submittedAt) {

    static SummaryBody of(Summary s) {
      return new SummaryBody(
          s.id(),
          s.tenantId(),
          s.type().code(),
          s.name(),
          s.country(),
          s.status().code(),
          s.createdAt(),
          s.submittedAt());
    }
  }

  record ApplicationBody(
      UUID id,
      UUID tenantId,
      String type,
      String name,
      String country,
      String status,
      List<BranchBody> branches,
      List<UUID> documentFileIds,
      Instant createdAt,
      Instant submittedAt,
      DecisionBody lastDecision,
      UUID reviewerAccountId) {

    static ApplicationBody of(Full f, boolean reviewer) {
      Summary s = f.summary();
      return new ApplicationBody(
          s.id(),
          s.tenantId(),
          s.type().code(),
          s.name(),
          s.country(),
          s.status().code(),
          f.branches().stream().map(BranchBody::of).toList(),
          f.documents(),
          s.createdAt(),
          s.submittedAt(),
          DecisionBody.of(f.lastDecision()),
          reviewer ? s.reviewerId() : null);
    }
  }

  private static final Instant LAST = Instant.parse("9999-12-31T00:00:00Z");

  private final Applications applications;

  ApplicationsController(Applications applications) {
    this.applications = applications;
  }

  @GetMapping
  Page<SummaryBody> mine(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Http.limit(limit, Http.MAX_LIMIT);
    return Page.of(
        applications.mine(account(token), Http.idCursor(cursor), limit + 1),
        limit,
        SummaryBody::of,
        s -> s.id().toString());
  }

  @PostMapping
  ResponseEntity<ApplicationBody> create(
      @AuthenticationPrincipal Jwt token, @RequestBody NewApplication body) {
    Full made =
        applications.create(
            account(token),
            TenantType.parse(body.type()),
            form(body.name(), body.country(), body.branches(), body.documentFileIds()));
    return ResponseEntity.created(URI.create("/v1/applications/" + made.summary().id()))
        .eTag(Http.etag(made.summary().version()))
        .body(ApplicationBody.of(made, false));
  }

  @GetMapping("/queue")
  Page<SummaryBody> queue(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(required = false) List<String> status,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    Http.requireReviewer(token);
    Http.limit(limit, Http.MAX_LIMIT);
    Set<TenantStatus> statuses =
        status == null || status.isEmpty()
            ? EnumSet.of(TenantStatus.SUBMITTED, TenantStatus.IN_REVIEW)
            : status.stream().map(TenantStatus::parse).collect(Collectors.toSet());
    return Page.of(
        applications.queue(statuses, position(cursor), limit + 1),
        limit,
        SummaryBody::of,
        ApplicationsController::cursor);
  }

  @GetMapping("/{id}")
  ResponseEntity<ApplicationBody> get(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    boolean reviewer = Http.reviews(token);
    return answer(applications.get(account(token), reviewer, id), reviewer);
  }

  @PutMapping("/{id}")
  ResponseEntity<ApplicationBody> replace(
      @AuthenticationPrincipal Jwt token,
      @PathVariable UUID id,
      @RequestHeader(name = "If-Match", required = false) String ifMatch,
      @RequestBody ApplicationForm body) {
    int version = Http.ifMatch(ifMatch);
    return answer(
        applications.replace(
            account(token),
            id,
            version,
            form(body.name(), body.country(), body.branches(), body.documentFileIds())),
        false);
  }

  @DeleteMapping("/{id}")
  ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    applications.delete(account(token), id);
    return ResponseEntity.noContent().build();
  }

  @PostMapping("/{id}/submission")
  ResponseEntity<ApplicationBody> submit(
      @AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    return answer(applications.submit(account(token), Http.emailVerified(token), id), false);
  }

  @PostMapping("/{id}/review")
  ResponseEntity<ApplicationBody> review(
      @AuthenticationPrincipal Jwt token, @PathVariable UUID id) {
    Http.requireReviewer(token);
    return answer(applications.startReview(account(token), id), true);
  }

  @PostMapping("/{id}/decisions")
  ResponseEntity<ApplicationBody> decide(
      @AuthenticationPrincipal Jwt token, @PathVariable UUID id, @RequestBody NewDecision body) {
    Http.requireReviewer(token);
    Decision decision =
        new Decision(Decision.Outcome.parse(body.decision()), body.reasonCode(), body.reason());
    Full decided = applications.decide(account(token), id, decision);
    return ResponseEntity.status(201)
        .eTag(Http.etag(decided.summary().version()))
        .body(ApplicationBody.of(decided, true));
  }

  private static ResponseEntity<ApplicationBody> answer(Full found, boolean reviewer) {
    return ResponseEntity.ok()
        .eTag(Http.etag(found.summary().version()))
        .body(ApplicationBody.of(found, reviewer));
  }

  private static UUID account(Jwt token) {
    return TokenClaims.accountId(token);
  }

  private static Registration form(
      String name, String country, List<BranchForm> branches, List<UUID> documents) {
    List<BranchDetails> details =
        branches == null
            ? null
            : branches.stream().map(b -> b == null ? null : b.details()).toList();
    return new Registration(name, country, details, documents);
  }

  private static String cursor(Summary s) {
    return Base64.getUrlEncoder()
        .withoutPadding()
        .encodeToString((s.submittedAt() + "|" + s.id()).getBytes(StandardCharsets.UTF_8));
  }

  private static QueuePosition position(String cursor) {
    if (cursor == null) {
      return null;
    }
    try {
      String[] parts =
          new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8).split("\\|");
      if (parts.length != 2) {
        throw Http.badCursor();
      }
      Instant at = Instant.parse(parts[0]);
      if (at.isBefore(Instant.EPOCH) || at.isAfter(LAST)) {
        throw Http.badCursor(); // PostgreSQL's timestamps end long before Java's
      }
      return new QueuePosition(at, UUID.fromString(parts[1]));
    } catch (IllegalArgumentException | DateTimeException e) {
      throw Http.badCursor();
    }
  }
}

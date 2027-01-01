package org.bibliotheca.audit.api;

import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Base64;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.audit.application.AuditLog;
import org.bibliotheca.audit.domain.AuditQuery;
import org.bibliotheca.audit.domain.AuditRecord;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/** GET /v1/audit-events (contracts/openapi/audit/v1.yaml). */
@RestController
@RequestMapping("/v1/audit-events")
class AuditEventsController {

  /** Proposed: the claim and role names are confirmed when auth is built (slice 1). */
  static final String ROLES_CLAIM = "roles";

  static final String READ_ROLE = "audit.read";

  private final AuditLog auditLog;

  AuditEventsController(AuditLog auditLog) {
    this.auditLog = auditLog;
  }

  @GetMapping
  AuditEventPage list(
      @AuthenticationPrincipal Jwt token,
      @RequestParam(name = "tenant_id", required = false) UUID tenantId,
      @RequestParam(name = "actor_account_id", required = false) UUID actorAccountId,
      @RequestParam(required = false) String action,
      @RequestParam(name = "target_type", required = false) String targetType,
      @RequestParam(name = "target_id", required = false) String targetId,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant from,
      @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
          Instant to,
      @RequestParam(required = false) String cursor,
      @RequestParam(defaultValue = "50") int limit) {
    requireReadRole(token);
    if (limit < 1 || limit > AuditQuery.MAX_LIMIT) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid limit", "limit must be from 1 to 200.");
    }
    AuditQuery query =
        new AuditQuery(
            tenantId,
            actorAccountId,
            action,
            targetType,
            targetId,
            from,
            to,
            cursor == null ? null : Cursors.decode(cursor),
            limit);
    query
        .problem()
        .ifPresent(name -> {
          throw new ProblemException(
              400, "VALIDATION_FAILED", "Invalid filter", name + " is not a valid value.");
        });
    AuditLog.Page page = auditLog.list(query);
    return new AuditEventPage(
        page.items().stream().map(AuditEvent::of).toList(),
        page.next() == null ? null : Cursors.encode(page.next()));
  }

  private static void requireReadRole(Jwt token) {
    List<String> roles = token.getClaimAsStringList(ROLES_CLAIM);
    if (roles == null || !roles.contains(READ_ROLE)) {
      throw new AccessDeniedException("missing role");
    }
  }

  record AuditEventPage(List<AuditEvent> items, String nextCursor) {}

  record AuditEvent(
      UUID id,
      Instant occurredAt,
      Instant recordedAt,
      String producer,
      String action,
      Actor actor,
      UUID tenantId,
      Target target,
      String reasonCode,
      String traceId) {

    static AuditEvent of(AuditRecord r) {
      return new AuditEvent(
          r.id(),
          r.occurredAt(),
          r.recordedAt(),
          r.producer(),
          r.action(),
          new Actor(r.actorType().name().toLowerCase(), r.actorAccountId()),
          r.tenantId(),
          r.targetType() == null ? null : new Target(r.targetType(), r.targetId()),
          r.reasonCode(),
          r.traceId());
    }
  }

  record Actor(String type, UUID accountId) {}

  record Target(String type, String id) {}

  /** An opaque cursor: where the last page ended. */
  static final class Cursors {
    private Cursors() {}

    static String encode(AuditQuery.Position p) {
      String raw = p.occurredAt() + "|" + p.id();
      return Base64.getUrlEncoder()
          .withoutPadding()
          .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    static AuditQuery.Position decode(String cursor) {
      try {
        String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
        int bar = raw.indexOf('|');
        return new AuditQuery.Position(
            Instant.parse(raw.substring(0, bar)), UUID.fromString(raw.substring(bar + 1)));
      } catch (IllegalArgumentException
          | DateTimeParseException
          | StringIndexOutOfBoundsException e) {
        throw new ProblemException(
            400, "INVALID_CURSOR", "Invalid cursor", "Start again from the first page.");
      }
    }
  }
}

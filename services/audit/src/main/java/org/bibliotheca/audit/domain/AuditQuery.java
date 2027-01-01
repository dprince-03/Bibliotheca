package org.bibliotheca.audit.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Filters for reading records; null means "any". Results are newest first.
 *
 * @param after the last record of the previous page, or null for the first page
 */
public record AuditQuery(
    UUID tenantId,
    UUID actorAccountId,
    String action,
    String targetType,
    String targetId,
    Instant from,
    Instant to,
    Position after,
    int limit) {

  public static final int MAX_LIMIT = 200;
  public static final int MAX_TEXT = 200;

  /** Dates any record could have. Far outside them PostgreSQL has no date to compare with. */
  private static final Instant EARLIEST = Instant.parse("1970-01-01T00:00:00Z");

  private static final Instant LATEST = Instant.parse("9999-12-31T23:59:59Z");

  /** The name of the first filter that no record could match, if there is one. */
  public Optional<String> problem() {
    if (action != null && (tooLong(action) || !AuditRules.ACTION.matcher(action).matches())) {
      return Optional.of("action");
    }
    if (targetType != null
        && (tooLong(targetType) || !AuditRules.TARGET_TYPE.matcher(targetType).matches())) {
      return Optional.of("target_type");
    }
    if (targetId != null
        && (tooLong(targetId) || targetId.chars().anyMatch(Character::isISOControl))) {
      return Optional.of("target_id");
    }
    if (outside(from)) {
      return Optional.of("from");
    }
    if (outside(to)) {
      return Optional.of("to");
    }
    return after != null && outside(after.occurredAt()) ? Optional.of("cursor") : Optional.empty();
  }

  private static boolean tooLong(String text) {
    return text.length() > MAX_TEXT;
  }

  private static boolean outside(Instant at) {
    return at != null && (at.isBefore(EARLIEST) || at.isAfter(LATEST));
  }

  /** Where a page ends, in the newest-first order. */
  public record Position(Instant occurredAt, UUID id) {}
}

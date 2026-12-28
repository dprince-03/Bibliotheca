package org.bibliotheca.audit.domain;

import java.time.Instant;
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

  /** Where a page ends, in the newest-first order. */
  public record Position(Instant occurredAt, UUID id) {}
}

package org.bibliotheca.audit.domain;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * One sensitive action: who, what, which tenant, when, why and the trace
 * (docs/SECURITY_AND_PRIVACY.md). IDs and codes only, never free text.
 *
 * @param id the event ID it was recorded from, so a repeat cannot add a second record
 * @param actorAccountId set only when the actor is an account
 * @param tenantId null when the action belongs to no tenant
 * @param targetType null with targetId when the action has no single target
 * @param reasonCode null when no reason applies
 * @param traceId null when the action was not traced
 * @param recordedAt when audit kept it; null until it is kept
 */
public record AuditRecord(
    UUID id,
    Instant occurredAt,
    String producer,
    String action,
    ActorType actorType,
    UUID actorAccountId,
    UUID tenantId,
    String targetType,
    String targetId,
    String reasonCode,
    String traceId,
    Instant recordedAt) {

  public Optional<UUID> tenant() {
    return Optional.ofNullable(tenantId);
  }
}

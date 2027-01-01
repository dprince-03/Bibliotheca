package org.bibliotheca.library.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface InvitationStore {

  /**
   * @param acceptedBy null until someone accepts
   */
  record Invitation(
      UUID id,
      UUID tenantId,
      String role,
      String emailHint,
      Instant createdAt,
      Instant expiresAt,
      UUID acceptedBy,
      boolean revoked) {}

  /** Makes this transaction the only one inviting for the tenant. */
  void lock(UUID tenantId);

  int sentSince(UUID tenantId, Instant since);

  int sentSince(UUID tenantId, byte[] emailHash, Instant since);

  /** Revokes the open invitation for the address, if there is one. */
  void revokeOpen(UUID tenantId, byte[] emailHash, Instant now);

  /** Undoes revokeOpen made at that time, unless a newer one is open. */
  void reopen(UUID tenantId, byte[] emailHash, Instant revokedAt);

  void create(Invitation invitation, byte[] emailHash, byte[] tokenHash, UUID invitedBy);

  /** For an invitation nobody was told about. */
  void delete(UUID tenantId, UUID id);

  /** Newest first. */
  List<Invitation> list(UUID tenantId, UUID beforeOrNull, int limit);

  /** False unless it was open. */
  boolean revoke(UUID tenantId, UUID id, Instant now);

  /** The invitation the link is for, whatever became of it. */
  Optional<Invitation> byToken(byte[] tokenHash);

  /** False unless it was open. Needs the invitation's tenant as the scope. */
  boolean accept(UUID tenantId, UUID id, UUID accountId, Instant now);

  /** Every tenant's that ended before then. */
  int deleteEndedBefore(Instant time);
}

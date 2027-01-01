package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Sessions and their refresh tokens. A refresh token is stored only as its SHA-256. */
public interface SessionStore {

  /** Why a session ended, as stored. */
  enum EndReason {
    SIGNED_OUT,
    REFRESH_REUSED,
    SUSPENDED,
    DELETED,
    PASSWORD_RESET
  }

  /**
   * @param twoStep whether sign-in passed two-step sign-in
   * @param deviceName as the client app named it, or null
   * @param tenantId the tenant the session acts for, or null to act as a reader
   */
  record Session(
      UUID id,
      UUID accountId,
      Instant createdAt,
      Instant lastUsedAt,
      Instant endedAt,
      boolean twoStep,
      String deviceName,
      UUID tenantId) {

    public boolean active() {
      return endedAt == null;
    }
  }

  /** A refresh token and its session, the session locked until the transaction ends. */
  record RefreshToken(Session session, Instant usedAt) {}

  void create(Session session, byte[] refreshTokenHash);

  Optional<RefreshToken> lockByRefreshToken(byte[] hash);

  /** Marks the old token used, adds the new one, and records the use. */
  void rotate(UUID sessionId, byte[] oldHash, byte[] newHash, Instant now);

  void end(UUID sessionId, EndReason reason, Instant now);

  /** Ends the session only if it is the account's own and still active. */
  void endOwned(UUID sessionId, UUID accountId, EndReason reason, Instant now);

  void endAll(UUID accountId, EndReason reason, Instant now);

  /** Ends every active session of the account but one. */
  void endAllExcept(UUID accountId, UUID keep, EndReason reason, Instant now);

  /** The session, locked until the transaction ends. */
  Optional<Session> lock(UUID sessionId);

  void setTenant(UUID sessionId, UUID tenantIdOrNull);

  /**
   * The account no longer has two-step sign-in: its sessions no longer count as having passed it,
   * and act as a reader, because staff roles need it (ACC-03).
   */
  void endTwoStep(UUID accountId);

  /** The account's sessions not yet ended, most recently used first. */
  List<Session> active(UUID accountId);

  void deleteAll(UUID accountId);
}

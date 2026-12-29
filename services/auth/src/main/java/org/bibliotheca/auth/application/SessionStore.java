package org.bibliotheca.auth.application;

import java.time.Instant;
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
   */
  record Session(
      UUID id,
      UUID accountId,
      Instant createdAt,
      Instant lastUsedAt,
      Instant endedAt,
      boolean twoStep) {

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

  void deleteAll(UUID accountId);
}

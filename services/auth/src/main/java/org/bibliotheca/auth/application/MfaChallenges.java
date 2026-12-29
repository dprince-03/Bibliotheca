package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** The step between a right password and a right code. Stored as the SHA-256 of its token. */
public interface MfaChallenges {

  record Challenge(UUID accountId, Instant expiresAt, int attempts, Instant usedAt) {}

  void create(byte[] tokenHash, UUID accountId, Instant expiresAt);

  /** Locked until the transaction ends. */
  Optional<Challenge> lock(byte[] tokenHash);

  void recordFailure(byte[] tokenHash);

  void markUsed(byte[] tokenHash, Instant at);

  /** Removes the account's unused challenges, after a password reset. */
  void endAll(UUID accountId);
}

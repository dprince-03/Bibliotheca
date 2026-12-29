package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** Password reset links, by the SHA-256 of their token. */
public interface ResetLinks {

  /** Adds a link and makes any earlier unused link for the account stop working. */
  void replace(UUID accountId, byte[] tokenHash, Instant expiresAt);

  /**
   * Marks the link used if it exists, is unused and has not expired.
   *
   * @return the account, only if this call used it
   */
  Optional<UUID> use(byte[] tokenHash, Instant now);
}

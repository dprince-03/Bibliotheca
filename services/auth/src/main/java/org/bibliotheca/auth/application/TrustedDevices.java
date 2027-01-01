package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.UUID;

/**
 * Devices a person chose to have remembered after a two-step sign-in: signing in there again needs
 * only the password. Stored as the SHA-256 of the device's token.
 */
public interface TrustedDevices {

  void add(byte[] tokenHash, UUID accountId, Instant expiresAt);

  /** Whether the token is this account's own and has not expired. */
  boolean trusts(UUID accountId, byte[] tokenHash, Instant now);

  /** Every device of the account needs a code again. */
  void forgetAll(UUID accountId);
}

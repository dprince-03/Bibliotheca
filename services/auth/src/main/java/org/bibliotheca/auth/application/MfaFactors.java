package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Authenticator app secrets (sealed at rest, ADR 0021) and backup code hashes. */
public interface MfaFactors {

  /**
   * @param confirmedAt null until the person enters a first code from the app
   * @param lastUsedStep the 30-second step of the last code accepted, or -1
   */
  record Factor(UUID accountId, byte[] secret, Instant confirmedAt, long lastUsedStep) {

    public boolean on() {
      return confirmedAt != null;
    }
  }

  /** The account's factor, locked until the transaction ends. */
  Optional<Factor> lock(UUID accountId);

  boolean on(UUID accountId);

  /** Replaces an unconfirmed secret; never a confirmed one. */
  void savePending(UUID accountId, byte[] secret);

  void confirm(UUID accountId, Instant at, long step);

  void useStep(UUID accountId, long step);

  /** Turns two-step sign-in off: the secret and every backup code go. */
  void remove(UUID accountId);

  void replaceBackupCodes(UUID accountId, List<byte[]> hashes);

  /** Marks the code used if it is the account's and unused; true only for that call. */
  boolean useBackupCode(UUID accountId, byte[] hash, Instant now);

  int backupCodesLeft(UUID accountId);
}

package org.bibliotheca.auth.application;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.auth.domain.EmailAddress;

/** Email and password sign-in details, one row per account. */
public interface Credentials {

  record Credential(
      UUID accountId,
      EmailAddress email,
      String passwordHash,
      Instant verifiedAt,
      Instant suspendedAt) {}

  /**
   * @return false if another account already has the address (in any case)
   */
  boolean add(UUID accountId, EmailAddress email, String passwordHash);

  Optional<Credential> byEmail(EmailAddress email);

  Optional<Credential> byAccount(UUID accountId);

  void markVerified(UUID accountId, Instant at);

  void changePassword(UUID accountId, String passwordHash);

  void markSuspended(UUID accountId, Instant at);

  /** Erases the account's credentials and its verification links; the address is free again. */
  void delete(UUID accountId);
}

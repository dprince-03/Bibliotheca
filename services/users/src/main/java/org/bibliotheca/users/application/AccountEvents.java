package org.bibliotheca.users.application;

import java.util.UUID;

/** Events users publishes about accounts, through the outbox, in the caller's transaction. */
public interface AccountEvents {

  /** {@code users.account.deleted.v1}: every service holding personal data erases the person's. */
  void deleted(UUID accountId);
}

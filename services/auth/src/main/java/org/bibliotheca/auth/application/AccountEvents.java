package org.bibliotheca.auth.application;

import java.util.UUID;

/** Events auth publishes, through the outbox. Called inside the transaction. IDs only. */
public interface AccountEvents {

  /** {@code auth.account.registered.v1}. */
  void registered(UUID accountId);

  /** {@code auth.session.started.v1}. */
  void sessionStarted(UUID accountId, UUID sessionId);
}

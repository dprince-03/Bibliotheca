package org.bibliotheca.auth.application;

import java.time.Clock;
import java.util.UUID;
import org.springframework.stereotype.Service;

/**
 * What auth does when users changes an account's status (ACC-12). Runs inside the event handler's
 * transaction, once per event.
 */
@Service
public class AccountLifecycle {

  private final Credentials credentials;
  private final SessionStore sessions;
  private final Clock clock;

  public AccountLifecycle(Credentials credentials, SessionStore sessions, Clock clock) {
    this.credentials = credentials;
    this.sessions = sessions;
    this.clock = clock;
  }

  /** {@code users.account.suspended.v1}: no new sign-ins, and every session ends now. */
  public void suspended(UUID accountId) {
    credentials.markSuspended(accountId, clock.instant());
    sessions.endAll(accountId, SessionStore.EndReason.SUSPENDED, clock.instant());
  }

  /**
   * {@code users.account.deleted.v1}, sent after the 30-day wait (ACC-07): the credentials and
   * sessions are erased, so the account cannot sign in and its address can be used again.
   */
  public void deleted(UUID accountId) {
    sessions.deleteAll(accountId);
    credentials.delete(accountId);
  }
}

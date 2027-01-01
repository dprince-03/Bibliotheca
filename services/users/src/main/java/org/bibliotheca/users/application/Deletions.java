package org.bibliotheca.users.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.users.domain.AccountStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Account deletion (ACC-07): the person asks, waits 30 days and can cancel; then their profile and
 * preferences are erased and {@code users.account.deleted.v1} tells every other service to erase
 * theirs. The account can be used during the wait, so the person can sign in to cancel.
 */
@Service
public class Deletions {

  /** The wait before erasure (decided: docs/SECURITY_AND_PRIVACY.md). */
  public static final Duration WAIT = Duration.ofDays(30);

  /** Accounts erased per transaction by one sweep. */
  static final int BATCH = 100;

  private final Me me;
  private final People people;
  private final RoleGrants grants;
  private final AccountEvents events;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Deletions(
      Me me,
      People people,
      RoleGrants grants,
      AccountEvents events,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    this.me = me;
    this.people = people;
    this.grants = grants;
    this.events = events;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
  }

  /**
   * Starts the wait. Asking again changes nothing and gives the same dates.
   *
   * @throws ProfileRefused {@code ACCOUNT_DELETED}
   */
  public People.Deletion request(UUID accountId) {
    return transactions.execute(status -> {
      People.Person person = me.current(accountId);
      if (person.status() == AccountStatus.BEING_DELETED) {
        return people.deletion(accountId).orElseThrow();
      }
      // To the microsecond, as PostgreSQL keeps it, so asking again gives the same dates.
      Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
      people.startDeletion(accountId, now, now.plus(WAIT));
      audit.byPerson("users.account.deletion-requested", accountId);
      return new People.Deletion(now, now.plus(WAIT));
    });
  }

  /** The pending deletion, if there is one. */
  public Optional<People.Deletion> pending(UUID accountId) {
    return transactions.execute(status -> {
      me.current(accountId);
      return people.deletion(accountId);
    });
  }

  /**
   * Cancels the wait; the account is as it was before the request.
   *
   * @return false if no deletion was pending
   */
  public boolean cancel(UUID accountId) {
    return Boolean.TRUE.equals(
        transactions.execute(status -> {
          if (me.current(accountId).status() != AccountStatus.BEING_DELETED) {
            return false;
          }
          people.cancelDeletion(accountId);
          audit.byPerson("users.account.deletion-cancelled", accountId);
          return true;
        }));
  }

  /**
   * Erases the accounts whose wait is over, a batch per transaction, until none are left. Safe to
   * run on every replica at once: each locks its own batch and skips the others'.
   *
   * @return how many were erased
   */
  public int sweep() {
    int total = 0;
    while (true) {
      Integer erased =
          transactions.execute(status -> {
            List<UUID> due = people.lockDueForErasure(clock.instant(), BATCH);
            for (UUID accountId : due) {
              grants.actFor(accountId);
              grants.deleteAll(accountId); // auth drops its copy on the event below
              people.erase(accountId);
              events.deleted(accountId);
              audit.byService("users.account.erased", accountId);
            }
            return due.size();
          });
      total += erased;
      if (erased < BATCH) {
        return total;
      }
    }
  }
}

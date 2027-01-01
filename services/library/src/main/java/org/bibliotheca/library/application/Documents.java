package org.bibliotheca.library.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Who may open a registration document, and deleting those nobody uses. */
@Service
public class Documents {

  private static final int BATCH = 100;

  private final DocumentStore store;
  private final DocumentFiles files;
  private final Scopes scopes;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Documents(
      DocumentStore store,
      DocumentFiles files,
      Scopes scopes,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.files = files;
    this.scopes = scopes;
    this.transactions = transactions;
    this.clock = clock;
  }

  /**
   * The applicant may, and platform staff once it was sent. The organisation's other staff may not:
   * these can be a person's identity papers.
   */
  public boolean mayRead(UUID file, UUID accountId, boolean reviewer) {
    return transactions.execute(status -> {
      scopes.review(); // to find it, whoever asks; the query decides
      return store.readable(file, accountId, reviewer);
    });
  }

  /**
   * One transaction for each, held while files is asked: the lock stops the same file being sent
   * again at that moment.
   *
   * @return how many were dealt with
   */
  public int deleteUnused() {
    int done = 0;
    while (done < BATCH && Boolean.TRUE.equals(transactions.execute(status -> deleteNext()))) {
      done++;
    }
    return done;
  }

  private boolean deleteNext() {
    scopes.sweep();
    Instant now = clock.instant().truncatedTo(ChronoUnit.MICROS);
    DocumentStore.Release next = store.nextRelease(now).orElse(null);
    if (next == null) {
      return false;
    }
    scopes.account(next.accountId()); // sees that person's applications
    if (store.inUse(next.fileId()) || files.release(next.accountId(), next.fileId())) {
      store.released(next);
    } else {
      // 1 minute, doubling to about a day.
      store.tryAgain(next, now.plus(Duration.ofMinutes(1L << Math.min(next.tries(), 10))));
    }
    return true;
  }
}

package org.bibliotheca.files.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.function.Supplier;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.domain.FileStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * Asks again for scans that got no answer, and clears storage. Every copy of the service may run it
 * at once: each step can be repeated without harm.
 */
@Service
public class Sweep {

  /** An upload that began just before its link ended has long finished by then. */
  static final Duration LINK_DEAD_AFTER = Duration.ofHours(1);

  static final Duration BLOCKED_KEPT = Duration.ofDays(30);
  static final Duration UNCLAIMED_KEPT = Duration.ofDays(30);

  /** A removed upload still counts towards its day's limit. */
  static final Duration COUNTED_FOR = Duration.ofDays(1);

  private static final int BATCH = 100;

  private final FileStore store;
  private final Storage storage;
  private final ScanQueue scans;
  private final Scopes scopes;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Sweep(
      FileStore store,
      Storage storage,
      ScanQueue scans,
      Scopes scopes,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.storage = storage;
    this.scans = scans;
    this.scopes = scopes;
    this.transactions = transactions;
    this.clock = clock;
  }

  public int askAgain() {
    List<StoredFile> due = all(() -> store.scansDue(clock.instant(), BATCH));
    int sent = 0;
    for (StoredFile file : due) {
      if (!scans.send(file)) {
        break; // the queue is down, and each was already put off
      }
      sent++;
    }
    return sent;
  }

  public int clear() {
    Instant now = clock.instant();
    Instant linkDead = now.minus(LINK_DEAD_AFTER);
    all(() -> store.removeOld(linkDead, now.minus(BLOCKED_KEPT), now.minus(UNCLAIMED_KEPT), now));
    List<StoredFile> files = all(() -> store.toClear(linkDead, BATCH));
    for (StoredFile file : files) {
      boolean linkIsDead = file.uploadExpiresAt().isBefore(linkDead);
      if (linkIsDead) {
        storage.delete(Area.QUARANTINE, file.incomingKey());
      }
      if (file.scanKey() != null && file.status() != FileStatus.CHECKING) {
        storage.delete(Area.QUARANTINE, file.scanKey());
      }
      if (file.status() == FileStatus.REMOVED) {
        storage.delete(Area.QUARANTINE, file.incomingKey());
        storage.delete(Area.DOCUMENTS, file.finalKey());
      }
      run(() -> store.cleared(file.id(), linkIsDead));
    }
    run(() -> store.deleteCleared(now.minus(COUNTED_FOR)));
    return files.size();
  }

  /** How long the scan that has waited longest has waited: for an alert. */
  public Duration oldestWait() {
    return all(store::oldestUnanswered)
        .map(asked -> Duration.between(asked, clock.instant()))
        .orElse(Duration.ZERO);
  }

  private <T> T all(Supplier<T> work) {
    return transactions.execute(status -> {
      scopes.everyFile();
      return work.get();
    });
  }

  private void run(Runnable work) {
    all(() -> {
      work.run();
      return null;
    });
  }
}

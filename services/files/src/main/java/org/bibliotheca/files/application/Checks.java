package org.bibliotheca.files.application;

import java.time.Clock;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import java.util.regex.Pattern;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.domain.FileStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** What the scan found. The same answer can come twice, and answers can come late. */
@Service
public class Checks {

  private static final Pattern REASON = Pattern.compile("[A-Z][A-Z_]{0,39}");

  private final FileStore store;
  private final Storage storage;
  private final Scopes scopes;
  private final FileEvents events;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Checks(
      FileStore store,
      Storage storage,
      Scopes scopes,
      FileEvents events,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.storage = storage;
    this.scopes = scopes;
    this.events = events;
    this.transactions = transactions;
    this.clock = clock;
  }

  public void clean(UUID id, String scanKey, String sha256) {
    StoredFile file = waiting(id, scanKey);
    if (file == null) {
      return;
    }
    storage.copy(Area.QUARANTINE, scanKey, Area.DOCUMENTS, file.finalKey());
    boolean ready =
        Boolean.TRUE.equals(
            transactions.execute(status -> {
              scopes.everyFile();
              boolean changed = store.ready(id, scanKey, sha256, now());
              if (changed) {
                events.ready(file);
              }
              return changed;
            }));
    if (ready) {
      return; // the sweep clears quarantine
    }
    FileStatus status = find(id);
    if (status != FileStatus.READY) { // removed meanwhile: leave no copy behind
      storage.delete(Area.DOCUMENTS, file.finalKey());
    }
  }

  public void refused(UUID id, String scanKey, String reasonCode) {
    StoredFile file = waiting(id, scanKey);
    if (file == null) {
      return;
    }
    String reason =
        reasonCode != null && REASON.matcher(reasonCode).matches() ? reasonCode : "CHECK_FAILED";
    transactions.executeWithoutResult(status -> {
      scopes.everyFile();
      if (store.blocked(id, scanKey, reason, now())) {
        events.blocked(file, reason);
      }
    });
  }

  /** The file if this is the answer it waits for, or null. */
  private StoredFile waiting(UUID id, String scanKey) {
    return transactions.execute(status -> {
      scopes.everyFile();
      return store
          .find(id)
          .filter(f -> f.status() == FileStatus.CHECKING && scanKey.equals(f.scanKey()))
          .orElse(null);
    });
  }

  private FileStatus find(UUID id) {
    return transactions.execute(status -> {
      scopes.everyFile();
      return store.find(id).map(StoredFile::status).orElse(null);
    });
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS);
  }
}

package org.bibliotheca.files.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.OptionalLong;
import java.util.UUID;
import org.bibliotheca.files.application.Refused.Kind;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.application.Storage.Link;
import org.bibliotheca.files.domain.FileStatus;
import org.bibliotheca.files.domain.Purpose;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** A person sending a file, straight to storage. */
@Service
public class Uploads {

  static final Duration LINK_LASTS = Duration.ofMinutes(15);
  static final int MAX_A_DAY = 50;

  /** How long the first scan may take before it is asked for again. */
  static final Duration SCAN_WAIT = Duration.ofMinutes(10);

  public record Ticket(StoredFile file, Link link) {}

  private final FileStore store;
  private final Storage storage;
  private final ScanQueue scans;
  private final Scopes scopes;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Uploads(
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

  public Ticket create(UUID accountId, UUID tenantId, Purpose purpose, String type, long bytes) {
    purpose.check(type, bytes);
    Instant now = now();
    StoredFile file =
        new StoredFile(
            Ids.newId(),
            accountId,
            tenantId,
            purpose,
            type,
            bytes,
            FileStatus.WAITING,
            null,
            null,
            now,
            now.plus(LINK_LASTS),
            null);
    transactions.executeWithoutResult(status -> {
      store.lockAccount(accountId);
      if (store.createdSince(accountId, now.minus(1, ChronoUnit.DAYS)) >= MAX_A_DAY) {
        throw new Refused(
            Kind.TOO_MANY, "TOO_MANY_UPLOADS", "Too many uploads today. Try tomorrow.");
      }
      store.create(file);
    });
    return new Ticket(file, storage.uploadLink(file.incomingKey(), type, bytes, LINK_LASTS));
  }

  public StoredFile get(UUID accountId, UUID id) {
    return transactions.execute(status -> own(accountId, id));
  }

  /**
   * The person says it is sent. Their link still works for a while, so the file is first copied to
   * a place no link can write, under a name nobody else has. What is scanned there is what becomes
   * the file.
   */
  public StoredFile complete(UUID accountId, UUID id) {
    StoredFile file = get(accountId, id);
    if (file.status() != FileStatus.WAITING) {
      return file;
    }
    checkSize(file, storage.size(Area.QUARANTINE, file.incomingKey()));
    String scanKey = "scan/" + id + "/" + UUID.randomUUID();
    storage.copy(Area.QUARANTINE, file.incomingKey(), Area.QUARANTINE, scanKey);
    boolean taken = false;
    StoredFile now;
    try {
      checkSize(file, storage.size(Area.QUARANTINE, scanKey)); // it may have changed in between
      taken =
          Boolean.TRUE.equals(
              transactions.execute(status -> store.checking(id, scanKey, now().plus(SCAN_WAIT))));
    } finally {
      if (!taken) {
        storage.delete(Area.QUARANTINE, scanKey);
      }
    }
    now = get(accountId, id);
    if (taken) {
      scans.send(now); // if the queue is down, the sweep sends it later
    }
    return now;
  }

  /** The person changed their mind. Once a service uses the file, only that service removes it. */
  public void delete(UUID accountId, UUID id) {
    transactions.executeWithoutResult(status -> {
      own(accountId, id);
      if (!store.removeUnclaimed(id, now())) {
        throw new Refused(Kind.CONFLICT, "FILE_IN_USE", "This file is in use.");
      }
    });
  }

  /** The person's account was erased. What a service uses stays until that service removes it. */
  public void accountDeleted(UUID accountId) {
    transactions.executeWithoutResult(status -> {
      scopes.everyFile();
      store.removeUnclaimedOf(accountId, now());
    });
  }

  private StoredFile own(UUID accountId, UUID id) {
    return store
        .find(id)
        .filter(f -> f.accountId().equals(accountId))
        .orElseThrow(Refused::notFound);
  }

  private static void checkSize(StoredFile file, OptionalLong found) {
    if (found.isEmpty()) {
      throw new Refused(Kind.CONFLICT, "NOT_UPLOADED", "The file has not arrived yet.");
    }
    if (found.getAsLong() != file.sizeBytes()) {
      throw new Refused(
          Kind.RULE, "SIZE_MISMATCH", "The file is not the size you asked to upload.");
    }
  }

  private Instant now() {
    return clock.instant().truncatedTo(ChronoUnit.MICROS); // as PostgreSQL keeps it
  }
}

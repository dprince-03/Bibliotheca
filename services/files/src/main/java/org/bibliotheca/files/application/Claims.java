package org.bibliotheca.files.application;

import java.time.Clock;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.bibliotheca.files.application.Refused.Kind;
import org.bibliotheca.files.domain.FileStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** What an owning service does with its files. A service reaches only files of its own purposes. */
@Service
public class Claims {

  private final FileStore store;
  private final Scopes scopes;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Claims(FileStore store, Scopes scopes, TransactionTemplate transactions, Clock clock) {
    this.store = store;
    this.scopes = scopes;
    this.transactions = transactions;
    this.clock = clock;
  }

  /** From now on the service decides how long the file stays. */
  public StoredFile claim(String service, UUID id, UUID uploader) {
    return transactions.execute(status -> {
      scopes.everyFile();
      StoredFile file =
          store
              .find(id)
              .filter(f -> f.purpose().owner().equals(service) && f.accountId().equals(uploader))
              .orElseThrow(Refused::notFound);
      if (file.status() != FileStatus.READY) {
        throw new Refused(Kind.CONFLICT, "FILE_NOT_READY", "This file has not passed its checks.");
      }
      if (!store.claim(id, clock.instant().truncatedTo(ChronoUnit.MICROS))) {
        throw Refused.notFound(); // removed this moment
      }
      return file;
    });
  }

  /** Deleting what is gone, or another service's, does nothing and says nothing. */
  public void delete(String service, UUID id) {
    transactions.executeWithoutResult(status -> {
      scopes.everyFile();
      store
          .find(id)
          .filter(f -> f.purpose().owner().equals(service))
          .ifPresent(f -> store.remove(id, clock.instant().truncatedTo(ChronoUnit.MICROS)));
    });
  }
}

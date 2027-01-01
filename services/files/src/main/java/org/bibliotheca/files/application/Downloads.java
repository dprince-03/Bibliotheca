package org.bibliotheca.files.application;

import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.files.application.FileOwners.Asker;
import org.bibliotheca.files.application.FileOwners.NoAnswer;
import org.bibliotheca.files.application.Refused.Kind;
import org.bibliotheca.files.application.Storage.Area;
import org.bibliotheca.files.application.Storage.Link;
import org.bibliotheca.files.domain.FileStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/** Short-lived links to ready files, for whoever the owning service says. */
@Service
public class Downloads {

  static final Duration LINK_LASTS = Duration.ofMinutes(5);
  private static final Logger log = LoggerFactory.getLogger(Downloads.class);
  private static final Map<String, String> EXTENSIONS =
      Map.of("application/pdf", ".pdf", "image/jpeg", ".jpg", "image/png", ".png");

  public record Download(StoredFile file, Link link, Instant expiresAt) {}

  private final FileStore store;
  private final Storage storage;
  private final FileOwners owners;
  private final Scopes scopes;
  private final AuditTrail audit;
  private final TransactionTemplate transactions;
  private final Clock clock;

  public Downloads(
      FileStore store,
      Storage storage,
      FileOwners owners,
      Scopes scopes,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    this.store = store;
    this.storage = storage;
    this.owners = owners;
    this.scopes = scopes;
    this.audit = audit;
    this.transactions = transactions;
    this.clock = clock;
  }

  /** One answer for a file that is not there, not ready or not for this person. */
  public Download link(Asker asker, UUID id) {
    StoredFile file =
        transactions.execute(status -> {
          scopes.everyFile();
          return store
              .find(id)
              .filter(f -> f.status() == FileStatus.READY)
              .orElseThrow(Refused::notFound);
        });
    boolean allowed;
    try {
      allowed = owners.allows(file.purpose().owner(), id, asker); // outside any transaction
    } catch (NoAnswer e) {
      log.warn("{} was not asked about a file: {}", file.purpose().owner(), e.getMessage());
      throw new Refused(
          Kind.UNAVAILABLE, "ACCESS_NOT_CHECKED", "It could not be checked. Try again later.");
    }
    if (!allowed) {
      throw Refused.notFound();
    }
    Instant expires = clock.instant().truncatedTo(ChronoUnit.SECONDS).plus(LINK_LASTS);
    Link link =
        storage.downloadLink(
            Area.DOCUMENTS,
            file.finalKey(),
            file.contentType(),
            file.purpose().code().replace('_', '-')
                + EXTENSIONS.getOrDefault(file.contentType(), ""),
            LINK_LASTS);
    transactions.executeWithoutResult(status ->
        audit.byPerson(
            "files.link.created", asker.accountId(), asker.tenantIdOrNull(), "file", id, null));
    return new Download(file, link, expires);
  }
}

package org.bibliotheca.library.application;

import java.time.Instant;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** Which documents are really the applicant's, and which are to be deleted. */
public interface DocumentStore {

  /** A file nobody uses any more. */
  record Release(UUID fileId, UUID accountId, int tries) {}

  /** Deletes these files later, unless something uses them then. */
  void releaseLater(UUID accountId, Collection<UUID> files, Instant due);

  /**
   * files confirmed the applicant uploaded them. Those no longer in the form stay to be deleted.
   */
  void claimed(UUID applicationId, UUID accountId, Collection<UUID> files, Instant now);

  /** The claimed documents of an application. */
  List<UUID> claimedIn(UUID applicationId);

  /** Every claimed document in what the account registered and nobody approved. */
  List<UUID> claimedUnapproved(UUID accountId);

  /** One file to delete, locked until the transaction ends. */
  Optional<Release> nextRelease(Instant now);

  /** Whether an application this transaction may see has claimed it. */
  boolean inUse(UUID file);

  void released(Release release);

  void tryAgain(Release release, Instant due);

  /** Whether the person applied with this document, or it waits for or had a staff decision. */
  boolean readable(UUID file, UUID accountId, boolean reviewer);
}

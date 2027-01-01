package org.bibliotheca.files.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/** File records. Call inside a transaction; row-level security limits what each one sees. */
public interface FileStore {

  /** One upload request at a time for a person, so a limit cannot be passed by asking at once. */
  void lockAccount(UUID accountId);

  int createdSince(UUID accountId, Instant since);

  void create(StoredFile file);

  /** Never a removed one. */
  Optional<StoredFile> find(UUID id);

  /**
   * @return false if it was not waiting any more
   */
  boolean checking(UUID id, String scanKey, Instant nextScan);

  /**
   * @return false if it was not being checked, or something else was scanned
   */
  boolean ready(UUID id, String scanKey, String sha256, Instant now);

  /**
   * @return false if it was not being checked, or something else was scanned
   */
  boolean blocked(UUID id, String scanKey, String reasonCode, Instant now);

  /**
   * @return false if it was already gone, or a service uses it
   */
  boolean removeUnclaimed(UUID id, Instant now);

  /**
   * @return false if it is not ready any more; claiming again is fine
   */
  boolean claim(UUID id, Instant now);

  /** Claimed or not. */
  void remove(UUID id, Instant now);

  /** Every file of this person that no service uses. */
  int removeUnclaimedOf(UUID accountId, Instant now);

  /** Files whose scan has no answer yet; each is put off, longer every time. */
  List<StoredFile> scansDue(Instant now, int limit);

  /** Uploads never finished, refused files and files nobody claimed, once they are old. */
  int removeOld(
      Instant unfinishedBefore, Instant blockedBefore, Instant unclaimedBefore, Instant now);

  /** Files with something in storage that should go. */
  List<StoredFile> toClear(Instant linkDeadBefore, int limit);

  /** Its quarantine copies are gone. */
  void cleared(UUID id, boolean incomingToo);

  /** Rows of removed files with nothing left in storage. */
  int deleteCleared(Instant createdBefore);

  /** When the scan that has waited longest was asked for. */
  Optional<Instant> oldestUnanswered();
}

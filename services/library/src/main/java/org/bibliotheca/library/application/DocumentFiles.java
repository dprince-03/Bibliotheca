package org.bibliotheca.library.application;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/** files, which keeps the documents themselves. Never called inside a transaction. */
public interface DocumentFiles {

  enum Claim {
    CLAIMED,
    /** Not there, or not this person's. */
    UNKNOWN,
    /** Not checked for viruses yet, or refused. */
    NOT_READY,
    /** files gave no answer. */
    NO_ANSWER
  }

  /** All at once, because each waits for an answer. */
  Map<UUID, Claim> claim(UUID uploader, List<UUID> files);

  /**
   * Deletes the file if this person uploaded it.
   *
   * @return false if files gave no answer, and it has to be asked again
   */
  boolean release(UUID uploader, UUID file);
}

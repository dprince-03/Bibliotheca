package org.bibliotheca.files.application;

import java.time.Instant;
import java.util.UUID;
import org.bibliotheca.files.domain.FileStatus;
import org.bibliotheca.files.domain.Purpose;

/**
 * A file's record.
 *
 * @param scanKey where it waits in quarantine, out of its uploader's reach; null before it is
 *     uploaded and after that copy is gone
 */
public record StoredFile(
    UUID id,
    UUID accountId,
    UUID tenantId,
    Purpose purpose,
    String contentType,
    long sizeBytes,
    FileStatus status,
    String reasonCode,
    String scanKey,
    Instant createdAt,
    Instant uploadExpiresAt,
    Instant claimedAt) {

  /** Where its uploader's link writes. */
  public String incomingKey() {
    return "incoming/" + id;
  }

  /** Where it stays once it is ready. */
  public String finalKey() {
    return id.toString();
  }
}

package org.bibliotheca.auth.domain;

import java.time.Instant;
import java.util.UUID;

/**
 * When one signing key is used. A key is published in the key set before it signs, so every cache
 * knows it before the first token it signs arrives, and stays published after it stops signing,
 * until no token it signed can still be valid.
 *
 * @param kid the key ID in the token header and the key set
 * @param publishFrom from when the key set holds it
 * @param signFrom from when new tokens are signed with it
 * @param signUntil until when new tokens are signed with it
 * @param publishUntil until when the key set holds it; then it is deleted
 */
public record KeySchedule(
    UUID kid, Instant publishFrom, Instant signFrom, Instant signUntil, Instant publishUntil) {

  public KeySchedule {
    if (publishFrom.isAfter(signFrom)
        || !signFrom.isBefore(signUntil)
        || signUntil.isAfter(publishUntil)) {
      throw new IllegalArgumentException("a key is published, then signs, then is removed");
    }
  }

  public boolean signsAt(Instant now) {
    return !now.isBefore(signFrom) && now.isBefore(signUntil);
  }

  public boolean publishedAt(Instant now) {
    return !now.isBefore(publishFrom) && now.isBefore(publishUntil);
  }
}

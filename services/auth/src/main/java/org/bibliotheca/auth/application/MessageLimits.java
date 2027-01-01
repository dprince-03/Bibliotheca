package org.bibliotheca.auth.application;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

/**
 * Limits the emails anyone can make auth send to one person by asking again and again. The window
 * is never longer than a link lives, so a person who asked always has a working link or can get
 * one.
 */
public interface MessageLimits {

  /** Emails of one type to one account in a {@link #WINDOW} (proposed 2027-01-01). */
  int MAX = 3;

  Duration WINDOW = Duration.ofMinutes(30);

  enum Type {
    VERIFY_EMAIL,
    ALREADY_REGISTERED,
    RESET_PASSWORD
  }

  /** Counts one more, inside the caller's transaction; false if it must not be sent. */
  boolean allow(UUID accountId, Type type, Instant now);
}

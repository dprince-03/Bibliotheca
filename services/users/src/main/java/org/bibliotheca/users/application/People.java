package org.bibliotheca.users.application;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.users.domain.AccountStatus;
import org.bibliotheca.users.domain.Preferences;
import org.bibliotheca.users.domain.Profile;

/** The store of people: accounts, their profiles and their preferences. */
public interface People {

  record Person(UUID accountId, AccountStatus status, Profile profile, Preferences preferences) {}

  /**
   * Makes the account, with an empty profile and default preferences, unless it exists (in any
   * status, deleted too).
   *
   * @return true if this call made it
   */
  boolean create(UUID accountId);

  /** The person, locked until the transaction ends. */
  Optional<Person> lock(UUID accountId);

  void saveProfile(UUID accountId, Profile profile);

  void savePreferences(UUID accountId, Preferences preferences);

  /** When a deletion was asked for, and when the account is erased. */
  record Deletion(Instant requestedAt, Instant eraseAt) {}

  Optional<Deletion> deletion(UUID accountId);

  /** Status {@code being_deleted}; the status it had is kept for a cancel. */
  void startDeletion(UUID accountId, Instant requestedAt, Instant eraseAt);

  /** Back to the status it had before the request. */
  void cancelDeletion(UUID accountId);

  /** Up to {@code limit} accounts whose wait is over, locked; others' locked rows are skipped. */
  List<UUID> lockDueForErasure(Instant now, int limit);

  /** Deletes the profile and preferences; the account row stays, status {@code deleted}. */
  void erase(UUID accountId);
}

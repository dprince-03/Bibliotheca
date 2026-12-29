package org.bibliotheca.users.application;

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
}

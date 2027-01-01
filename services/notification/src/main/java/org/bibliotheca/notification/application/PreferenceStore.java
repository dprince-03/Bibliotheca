package org.bibliotheca.notification.application;

import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.notification.domain.Preferences;
import org.bibliotheca.notification.domain.QuietHours;

/** What people chose. Someone who never chose has {@link Preferences#DEFAULT}. */
public interface PreferenceStore {

  Preferences of(UUID accountId);

  /**
   * Changes only what was given, in one step, so two changes at the same moment both stay.
   *
   * @param push null keeps it
   * @param email null keeps it
   * @param quietHours null keeps them; empty turns them off
   * @return everything as it is now
   */
  Preferences change(UUID accountId, Boolean push, Boolean email, Optional<QuietHours> quietHours);

  void erase(UUID accountId);
}

package org.bibliotheca.notification.application;

import java.util.UUID;
import org.bibliotheca.notification.domain.Preferences;

/** What people chose. Someone who never chose has {@link Preferences#DEFAULT}. */
public interface PreferenceStore {

  Preferences of(UUID accountId);

  void save(UUID accountId, Preferences preferences);

  void erase(UUID accountId);
}

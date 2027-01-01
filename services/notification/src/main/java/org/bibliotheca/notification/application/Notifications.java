package org.bibliotheca.notification.application;

import java.time.Clock;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.notification.domain.InboxItem;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;

/** What each domain event tells a person. */
@Service
public class Notifications {

  static final String NEW_SIGN_IN = "new_sign_in";

  private final Inbox inbox;
  private final PreferenceStore preferences;
  private final Devices devices;
  private final Clock clock;

  Notifications(Inbox inbox, PreferenceStore preferences, Devices devices, Clock clock) {
    this.inbox = inbox;
    this.preferences = preferences;
    this.devices = devices;
    this.clock = clock;
  }

  /**
   * "New sign-in": required, in the app and by email (design brief, Notifications). The email waits
   * for a way to ask auth for the address (ADR 0023; docs/plan.md, open question).
   */
  public void signedIn(UUID eventId, UUID accountId, UUID sessionId) {
    inbox.add(
        new InboxItem(
            Ids.newId(),
            accountId,
            NEW_SIGN_IN,
            Map.of("session_id", sessionId.toString()),
            clock.instant(),
            null),
        eventId);
  }

  /** The account was deleted after its 30-day wait: everything kept about the person goes. */
  public void erase(UUID accountId) {
    inbox.erase(accountId);
    preferences.erase(accountId);
    devices.erase(accountId);
  }
}

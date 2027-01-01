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
  private final AddressBook addresses;
  private final EmailQueue emails;
  private final Clock clock;

  Notifications(
      Inbox inbox,
      PreferenceStore preferences,
      Devices devices,
      AddressBook addresses,
      EmailQueue emails,
      Clock clock) {
    this.inbox = inbox;
    this.preferences = preferences;
    this.devices = devices;
    this.addresses = addresses;
    this.emails = emails;
    this.clock = clock;
  }

  /**
   * "New sign-in": required, in the app and by email (design brief, Notifications). Only a verified
   * address gets the email: until then it may be a stranger's. The event comes again if auth or the
   * queue is down, and both halves then do nothing twice: the inbox keeps one item per event, and
   * the email has the event's ID.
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
    addresses
        .of(accountId)
        .filter(AddressBook.Address::verified)
        .ifPresent(a ->
            emails.send(
                new EmailQueue.Email(
                    eventId,
                    accountId,
                    a.email(),
                    NEW_SIGN_IN,
                    AccountMessages.DEFAULT_LANGUAGE,
                    null),
                EmailQueue.Priority.URGENT));
  }

  /** The account was deleted after its 30-day wait: everything kept about the person goes. */
  public void erase(UUID accountId) {
    inbox.erase(accountId);
    preferences.erase(accountId);
    devices.erase(accountId);
  }
}

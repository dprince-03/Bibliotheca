package org.bibliotheca.notification.application;

import java.time.Clock;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.bibliotheca.notification.domain.InboxItem;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;

/** What each domain event tells a person. */
@Service
public class Notifications {

  static final String NEW_SIGN_IN = "new_sign_in";

  /** What platform staff can decide about a registration; the message's type follows from it. */
  public enum Decision {
    APPROVED,
    REJECTED,
    NEEDS_INFORMATION;

    String type() {
      return "application_" + name().toLowerCase(Locale.ROOT);
    }
  }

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

  /** "New sign-in": about the safety of the account. */
  public void signedIn(UUID eventId, UUID accountId, UUID sessionId) {
    tell(eventId, accountId, NEW_SIGN_IN, Map.of("session_id", sessionId.toString()));
  }

  /** The answer to a registration the person sent (LIB-02). They read the reason in the app. */
  public void applicationDecided(UUID eventId, UUID accountId, UUID tenantId, Decision decision) {
    tell(eventId, accountId, decision.type(), Map.of("tenant_id", tenantId.toString()));
  }

  /**
   * A required message, in the app and by email (design brief, Notifications). Only a verified
   * address gets the email: until then it may be a stranger's. The event comes again if auth or the
   * queue is down, and both halves then do nothing twice: the inbox keeps one item per event, and
   * the email has the event's ID.
   */
  private void tell(UUID eventId, UUID accountId, String type, Map<String, String> ids) {
    inbox.add(new InboxItem(Ids.newId(), accountId, type, ids, clock.instant(), null), eventId);
    addresses
        .of(accountId)
        .filter(AddressBook.Address::verified)
        .ifPresent(a ->
            emails.send(
                new EmailQueue.Email(
                    eventId,
                    accountId,
                    a.email(),
                    type,
                    AccountMessages.DEFAULT_LANGUAGE,
                    null,
                    Map.of()),
                EmailQueue.Priority.URGENT));
  }

  /** The account was deleted after its 30-day wait: everything kept about the person goes. */
  public void erase(UUID accountId) {
    inbox.erase(accountId);
    preferences.erase(accountId);
    devices.erase(accountId);
  }
}

package org.bibliotheca.notification.application;

import java.util.Map;
import java.util.UUID;
import org.bibliotheca.notification.application.EmailQueue.Email;
import org.bibliotheca.notification.application.EmailQueue.Priority;
import org.bibliotheca.notification.domain.AccountMessageType;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;

/** Messages auth hands over directly: always sent, always by email, always urgent. */
@Service
public class AccountMessages {

  /** Until notification knows each person's language (docs/plan.md, open question). */
  static final String DEFAULT_LANGUAGE = "en";

  private final EmailQueue emails;

  AccountMessages(EmailQueue emails) {
    this.emails = emails;
  }

  public void send(UUID accountId, AccountMessageType type, String to, String link) {
    if (type.hasLink() != (link != null)) {
      throw new IllegalArgumentException(
          type.code() + (link == null ? " needs" : " has no") + " link");
    }
    emails.send(
        new Email(Ids.newId(), accountId, to, type.code(), DEFAULT_LANGUAGE, link, Map.of()),
        Priority.URGENT);
  }
}

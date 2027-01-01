package org.bibliotheca.notification.application;

import java.util.Map;
import org.bibliotheca.notification.application.EmailQueue.Email;
import org.bibliotheca.notification.application.EmailQueue.Priority;
import org.bibliotheca.platform.ids.Ids;
import org.springframework.stereotype.Service;

/**
 * Invitations library hands over directly, because the link is a secret (ADR 0022). Only by email:
 * the address may have no account, so there is no inbox to put it in.
 */
@Service
public class Invitations {

  private final EmailQueue emails;

  Invitations(EmailQueue emails) {
    this.emails = emails;
  }

  public void toStaff(String to, String link, String tenantName, String role) {
    emails.send(
        new Email(
            Ids.newId(),
            null,
            to,
            "staff_invitation",
            AccountMessages.DEFAULT_LANGUAGE,
            link,
            Map.of("tenant_name", tenantName, "role", role)),
        Priority.URGENT);
  }
}

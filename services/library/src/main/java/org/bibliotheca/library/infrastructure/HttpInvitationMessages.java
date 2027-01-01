package org.bibliotheca.library.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.util.Map;
import org.bibliotheca.library.application.InvitationMessages;
import org.bibliotheca.library.domain.EmailAddress;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCalls.NoAnswer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Hands an invitation to notification. */
public final class HttpInvitationMessages implements InvitationMessages {

  private static final Logger log = LoggerFactory.getLogger(HttpInvitationMessages.class);

  private final ServiceCalls calls;
  private final URI endpoint;
  private final String webUrl;
  private final Counter failed;

  public HttpInvitationMessages(
      ServiceCalls calls, URI notification, String webUrl, MeterRegistry meters) {
    this.calls = calls;
    this.endpoint = notification.resolve("/v1/internal/invitation-messages");
    this.webUrl = webUrl;
    this.failed =
        Counter.builder("library.invitation_messages.failed")
            .description("Invitations notification did not accept")
            .register(meters);
  }

  @Override
  public boolean send(EmailAddress to, String secret, String tenantName, String role) {
    String why;
    try {
      int status =
          calls
              .call(
                  "notification",
                  "POST",
                  endpoint,
                  Map.of(
                      "type",
                      "staff_invitation",
                      "email",
                      to.value(),
                      // In the fragment, which browsers never send to a server or a log.
                      "link",
                      webUrl + "/accept-invitation#token=" + secret,
                      "tenant_name",
                      tenantName,
                      "role",
                      role))
              .status();
      if (status == 202) {
        return true;
      }
      why = "notification status " + status;
    } catch (NoAnswer e) {
      why = e.getMessage();
    }
    failed.increment();
    log.warn("An invitation was not sent: {}", why); // never the address, the link or a body
    return false;
  }
}

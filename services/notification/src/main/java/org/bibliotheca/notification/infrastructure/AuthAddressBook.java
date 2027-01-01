package org.bibliotheca.notification.infrastructure;

import java.net.URI;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.notification.application.AddressBook;
import org.bibliotheca.platform.calls.ServiceCalls;
import org.bibliotheca.platform.calls.ServiceCalls.NoAnswer;
import org.bibliotheca.platform.calls.ServiceCalls.Reply;
import tools.jackson.databind.JsonNode;

/** Asks auth, with a service token (ADR 0024). */
public final class AuthAddressBook implements AddressBook {

  private final ServiceCalls calls;
  private final URI auth;

  /**
   * @param auth such as {@code http://auth:8080}
   */
  public AuthAddressBook(ServiceCalls calls, URI auth) {
    this.calls = calls;
    this.auth = auth;
  }

  @Override
  public Optional<Address> of(UUID accountId) {
    try {
      Reply reply =
          calls.call(
              "auth",
              "GET",
              auth.resolve("/v1/internal/accounts/" + accountId + "/email-address"),
              null);
      if (reply.status() == 404) {
        return Optional.empty();
      }
      // The status, and never the body, which may hold the address.
      if (reply.status() != 200) {
        throw new AddressBookUnavailable("status " + reply.status(), null);
      }
      JsonNode body = reply.json();
      String email = body.path("email").asString("");
      if (email.isEmpty()) {
        throw new AddressBookUnavailable("no address in the answer", null);
      }
      return Optional.of(new Address(email, body.path("verified").asBoolean(false)));
    } catch (NoAnswer e) {
      throw new AddressBookUnavailable(e.getMessage(), null);
    }
  }
}

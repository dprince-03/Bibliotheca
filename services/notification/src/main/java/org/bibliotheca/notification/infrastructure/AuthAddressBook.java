package org.bibliotheca.notification.infrastructure;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Optional;
import java.util.UUID;
import org.bibliotheca.notification.application.AddressBook;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Asks auth, with a service token it gets for this service's secret (ADR 0024). A token lasts a
 * minute and is used again for half of that.
 */
public final class AuthAddressBook implements AddressBook {

  private static final ObjectMapper JSON = new ObjectMapper();

  private record Token(String value, long usableUntilNanos) {}

  private final HttpClient http;
  private final URI auth;
  private final Duration timeout;
  private final String basic;
  private volatile Token token;

  /**
   * @param auth such as {@code http://auth:8080}
   */
  public AuthAddressBook(HttpClient http, URI auth, Duration timeout, String secret) {
    this.http = http;
    this.auth = auth;
    this.timeout = timeout;
    this.basic =
        "Basic "
            + Base64.getEncoder()
                .encodeToString(("notification:" + secret).getBytes(StandardCharsets.UTF_8));
  }

  @Override
  public Optional<Address> of(UUID accountId) {
    HttpResponse<String> response =
        send(
            HttpRequest.newBuilder(
                    auth.resolve("/v1/internal/accounts/" + accountId + "/email-address"))
                .header("Authorization", "Bearer " + token()));
    if (response.statusCode() == 404) {
      return Optional.empty();
    }
    if (response.statusCode() == 401) {
      token = null; // such as after auth changed its keys: the next try gets a new one
    }
    JsonNode body = ok(response, "address");
    return Optional.of(new Address(text(body, "email"), body.path("verified").asBoolean(false)));
  }

  private String token() {
    Token current = token;
    if (current != null && System.nanoTime() - current.usableUntilNanos() < 0) {
      return current.value();
    }
    long now = System.nanoTime();
    JsonNode body =
        ok(
            send(
                HttpRequest.newBuilder(auth.resolve("/v1/internal/service-tokens"))
                    .header("Authorization", basic)
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString("{\"audience\":\"auth\"}"))),
            "token");
    Duration usable = Duration.ofSeconds(body.path("expires_in").asInt(0)).dividedBy(2);
    Token fresh = new Token(text(body, "access_token"), now + usable.toNanos());
    token = fresh;
    return fresh.value();
  }

  private HttpResponse<String> send(HttpRequest.Builder request) {
    try {
      return http.send(request.timeout(timeout).build(), HttpResponse.BodyHandlers.ofString());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new AddressBookUnavailable("interrupted", e);
    } catch (IOException e) {
      throw new AddressBookUnavailable(e.getClass().getSimpleName(), e);
    }
  }

  /** What was asked for and the status; never the body, which may hold the address. */
  private static JsonNode ok(HttpResponse<String> response, String what) {
    if (response.statusCode() != 200) {
      throw new AddressBookUnavailable(what + " status " + response.statusCode(), null);
    }
    try {
      return JSON.readTree(response.body());
    } catch (JacksonException e) {
      throw new AddressBookUnavailable(what + " not readable", null);
    }
  }

  private static String text(JsonNode body, String field) {
    String value = body.path(field).asString("");
    if (value.isEmpty()) {
      throw new AddressBookUnavailable("no " + field, null);
    }
    return value;
  }
}

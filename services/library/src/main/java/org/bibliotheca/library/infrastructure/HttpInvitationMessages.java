package org.bibliotheca.library.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import org.bibliotheca.library.application.InvitationMessages;
import org.bibliotheca.library.domain.EmailAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Hands an invitation to notification, with a service token that auth gives for this service's
 * secret (ADR 0024). A token lasts a minute and is used again for half of that.
 */
public final class HttpInvitationMessages implements InvitationMessages {

  private static final Logger log = LoggerFactory.getLogger(HttpInvitationMessages.class);
  private static final ObjectMapper JSON = new ObjectMapper();

  private record Token(String value, long usableUntilNanos) {}

  /** Why it was not sent: never the address, the link or a body. */
  private static final class NotSent extends Exception {
    NotSent(String why) {
      super(why, null, false, false);
    }
  }

  private final HttpClient http;
  private final URI auth;
  private final URI endpoint;
  private final String webUrl;
  private final Duration timeout;
  private final String basic;
  private final Counter failed;
  private volatile Token token;

  /**
   * @param secret empty when this service has none yet, and then nothing is sent
   */
  public HttpInvitationMessages(
      HttpClient http,
      URI auth,
      URI notification,
      String webUrl,
      Duration timeout,
      String secret,
      MeterRegistry meters) {
    this.http = http;
    this.auth = auth.resolve("/v1/internal/service-tokens");
    this.endpoint = notification.resolve("/v1/internal/invitation-messages");
    this.webUrl = webUrl;
    this.timeout = timeout;
    this.basic =
        secret.isBlank()
            ? null
            : "Basic "
                + Base64.getEncoder()
                    .encodeToString(("library:" + secret).getBytes(StandardCharsets.UTF_8));
    this.failed =
        Counter.builder("library.invitation_messages.failed")
            .description("Invitations notification did not accept")
            .register(meters);
  }

  @Override
  public boolean send(EmailAddress to, String secret, String tenantName, String role) {
    try {
      HttpResponse<String> response =
          call(
              HttpRequest.newBuilder(endpoint).header("Authorization", "Bearer " + token()),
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
                  role));
      if (response.statusCode() == 401) {
        token = null; // such as after auth changed its keys: the next try gets a new one
      }
      if (response.statusCode() != 202) {
        throw new NotSent("notification status " + response.statusCode());
      }
      return true;
    } catch (NotSent e) {
      failed.increment();
      log.warn("An invitation was not sent: {}", e.getMessage());
      return false;
    }
  }

  private String token() throws NotSent {
    Token current = token;
    if (current != null && System.nanoTime() - current.usableUntilNanos() < 0) {
      return current.value();
    }
    if (basic == null) {
      throw new NotSent("SERVICE_SECRET is not set");
    }
    long now = System.nanoTime();
    HttpResponse<String> response =
        call(
            HttpRequest.newBuilder(auth).header("Authorization", basic),
            Map.of("audience", "notification"));
    if (response.statusCode() != 200) {
      throw new NotSent("auth status " + response.statusCode());
    }
    JsonNode body;
    try {
      body = JSON.readTree(response.body());
    } catch (JacksonException e) {
      throw new NotSent("auth's answer was not readable");
    }
    String value = body.path("access_token").asString("");
    if (value.isEmpty()) {
      throw new NotSent("auth gave no token");
    }
    Duration usable = Duration.ofSeconds(body.path("expires_in").asInt(0)).dividedBy(2);
    token = new Token(value, now + usable.toNanos());
    return value;
  }

  private HttpResponse<String> call(HttpRequest.Builder request, Map<String, String> body)
      throws NotSent {
    try {
      return http.send(
          request
              .timeout(timeout)
              .header("Content-Type", "application/json")
              .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
              .build(),
          HttpResponse.BodyHandlers.ofString());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new NotSent("interrupted");
    } catch (IOException e) {
      throw new NotSent(e.getClass().getSimpleName());
    }
  }
}

package org.bibliotheca.platform.calls;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Calls to other services' {@code /v1/internal/**}, with a service token that auth gives for this
 * service's secret (ADR 0024). A token is used again for half its life.
 *
 * <p>Call it outside a database transaction, so a slow service never holds a connection.
 */
public final class ServiceCalls {

  private static final ObjectMapper JSON = new ObjectMapper();

  /** What the other service answered, whatever the status. */
  public record Reply(int status, String text) {

    /**
     * @throws NoAnswer if it is not JSON
     */
    public JsonNode json() {
      try {
        return JSON.readTree(text);
      } catch (JacksonException e) {
        throw new NoAnswer("its answer was not JSON");
      }
    }

    @Override
    public String toString() {
      return "Reply[status=" + status + "]"; // the text can be personal
    }
  }

  /** The service could not be asked, or what it said cannot be used. Safe to log. */
  public static final class NoAnswer extends RuntimeException {
    public NoAnswer(String why) {
      super(why, null, false, false);
    }
  }

  private record Token(String value, long usableUntilNanos) {}

  private final HttpClient http;
  private final URI tokens;
  private final String basic;
  private final Duration timeout;
  private final Map<String, Token> held = new ConcurrentHashMap<>();

  /**
   * @param service this service's name, as auth knows it
   * @param secret empty when it has none yet, and then every call is a {@link NoAnswer}
   * @param timeout for each request. A call can take two: a token, then the call
   */
  public ServiceCalls(HttpClient http, URI auth, String service, String secret, Duration timeout) {
    this.http = http;
    this.tokens = auth.resolve("/v1/internal/service-tokens");
    this.timeout = timeout;
    this.basic =
        secret == null || secret.isBlank()
            ? null
            : "Basic "
                + Base64.getEncoder()
                    .encodeToString((service + ":" + secret).getBytes(StandardCharsets.UTF_8));
  }

  /**
   * @param audience the service being called
   * @param body sent as JSON with its keys as they are, or null for none
   * @throws NoAnswer if there is no answer, or the token was refused
   */
  public Reply call(String audience, String method, URI to, Object body) {
    Reply reply = send(method, to, "Bearer " + token(audience), body);
    if (reply.status() == 401) {
      held.remove(audience); // such as after auth changed its keys: the next call gets a new one
      throw new NoAnswer(audience + " refused the token");
    }
    return reply;
  }

  private String token(String audience) {
    if (basic == null) {
      throw new NoAnswer("SERVICE_SECRET is not set");
    }
    Token current = held.get(audience);
    if (current != null && System.nanoTime() - current.usableUntilNanos() < 0) {
      return current.value();
    }
    long now = System.nanoTime();
    Reply reply = send("POST", tokens, basic, Map.of("audience", audience));
    if (reply.status() != 200) {
      throw new NoAnswer("auth gave no token, status " + reply.status());
    }
    JsonNode body = reply.json();
    String value = body.path("access_token").asString("");
    if (value.isEmpty()) {
      throw new NoAnswer("auth gave no token");
    }
    Duration usable = Duration.ofSeconds(body.path("expires_in").asInt(0)).dividedBy(2);
    held.put(audience, new Token(value, now + usable.toNanos()));
    return value;
  }

  private Reply send(String method, URI to, String authorization, Object body) {
    try {
      HttpResponse<String> response =
          http.send(
              HttpRequest.newBuilder(to)
                  .timeout(timeout)
                  .header("Authorization", authorization)
                  .header("Content-Type", "application/json")
                  .method(
                      method,
                      body == null
                          ? HttpRequest.BodyPublishers.noBody()
                          : HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                  .build(),
              HttpResponse.BodyHandlers.ofString());
      return new Reply(response.statusCode(), response.body());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new NoAnswer("interrupted");
    } catch (IOException e) {
      throw new NoAnswer(e.getClass().getSimpleName());
    }
  }
}

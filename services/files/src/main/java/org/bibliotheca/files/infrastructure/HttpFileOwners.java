package org.bibliotheca.files.infrastructure;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import org.bibliotheca.files.application.FileOwners;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.ObjectMapper;

/**
 * Asks the owning service at /v1/internal/file-access-checks, with a service token that auth gives
 * for this service's secret (ADR 0024). A token lasts a minute and is used again for half of that.
 */
public final class HttpFileOwners implements FileOwners {

  private static final ObjectMapper JSON = new ObjectMapper();

  private record Token(String value, long usableUntilNanos) {}

  private final HttpClient http;
  private final URI tokens;
  private final Map<String, URI> owners;
  private final Duration timeout;
  private final String basic;
  private final Map<String, Token> held = new ConcurrentHashMap<>();

  /**
   * @param secret empty when this service has none yet, and then nobody gets a link
   */
  public HttpFileOwners(
      HttpClient http, URI auth, Map<String, URI> owners, Duration timeout, String secret) {
    this.http = http;
    this.tokens = auth.resolve("/v1/internal/service-tokens");
    this.owners = Map.copyOf(owners);
    this.timeout = timeout;
    this.basic =
        secret.isBlank()
            ? null
            : "Basic "
                + Base64.getEncoder()
                    .encodeToString(("files:" + secret).getBytes(StandardCharsets.UTF_8));
  }

  @Override
  public boolean allows(String owner, UUID fileId, Asker asker) {
    URI address = owners.get(owner);
    if (address == null) {
      throw new NoAnswer("no address is set");
    }
    Map<String, Object> question = new LinkedHashMap<>();
    question.put("file_id", fileId.toString());
    question.put("account_id", asker.accountId().toString());
    if (asker.tenantIdOrNull() != null) {
      question.put("tenant_id", asker.tenantIdOrNull().toString());
    }
    question.put("roles", asker.roles().stream().sorted().toList());
    HttpResponse<String> response =
        call(
            address.resolve("/v1/internal/file-access-checks"), "Bearer " + token(owner), question);
    if (response.statusCode() == 401) {
      held.remove(owner); // such as after auth changed its keys: the next try gets a new one
    }
    JsonNode allowed = read(response, "its").path("allowed");
    if (!allowed.isBoolean()) {
      throw new NoAnswer("its answer was not understood");
    }
    return allowed.asBoolean();
  }

  private String token(String owner) {
    Token current = held.get(owner);
    if (current != null && System.nanoTime() - current.usableUntilNanos() < 0) {
      return current.value();
    }
    if (basic == null) {
      throw new NoAnswer("SERVICE_SECRET is not set");
    }
    long now = System.nanoTime();
    JsonNode body = read(call(tokens, basic, Map.of("audience", owner)), "auth's");
    String value = body.path("access_token").asString("");
    if (value.isEmpty()) {
      throw new NoAnswer("auth gave no token");
    }
    Duration usable = Duration.ofSeconds(body.path("expires_in").asInt(0)).dividedBy(2);
    held.put(owner, new Token(value, now + usable.toNanos()));
    return value;
  }

  private static JsonNode read(HttpResponse<String> response, String whose) {
    if (response.statusCode() != 200) {
      throw new NoAnswer(whose + " status was " + response.statusCode());
    }
    try {
      return JSON.readTree(response.body());
    } catch (JacksonException e) {
      throw new NoAnswer(whose + " answer was not JSON");
    }
  }

  private HttpResponse<String> call(URI to, String authorization, Object body) {
    try {
      return http.send(
          HttpRequest.newBuilder(to)
              .timeout(timeout)
              .header("Authorization", authorization)
              .header("Content-Type", "application/json")
              .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
              .build(),
          HttpResponse.BodyHandlers.ofString());
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      throw new NoAnswer("interrupted");
    } catch (IOException e) {
      throw new NoAnswer(e.getClass().getSimpleName());
    }
  }
}

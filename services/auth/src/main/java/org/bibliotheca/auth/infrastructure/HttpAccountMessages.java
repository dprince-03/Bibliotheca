package org.bibliotheca.auth.infrastructure;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Supplier;
import org.bibliotheca.auth.application.AccountMessages;
import org.bibliotheca.auth.domain.EmailAddress;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import tools.jackson.databind.ObjectMapper;

/**
 * Hands messages to notification (ADR 0022). Each call runs on its own thread, so the person's
 * request never waits for it: an answer that took longer for an address with an account would show
 * which addresses have one. A failed call is not retried; the person asks for a new link.
 */
public final class HttpAccountMessages implements AccountMessages, AutoCloseable {

  private static final Logger log = LoggerFactory.getLogger(HttpAccountMessages.class);
  private static final ObjectMapper JSON = new ObjectMapper();

  private final HttpClient http;
  private final URI endpoint;
  private final Duration timeout;
  private final Supplier<String> serviceToken;
  private final Counter failed;
  private final ExecutorService sender = Executors.newVirtualThreadPerTaskExecutor();

  /**
   * @param notificationUrl such as {@code http://notification:8080}
   * @param serviceToken a fresh service token for notification
   */
  public HttpAccountMessages(
      HttpClient http,
      URI notificationUrl,
      Duration timeout,
      Supplier<String> serviceToken,
      MeterRegistry meters) {
    this.http = http;
    this.endpoint = notificationUrl.resolve("/v1/internal/account-messages");
    this.timeout = timeout;
    this.serviceToken = serviceToken;
    this.failed =
        Counter.builder("auth.account_messages.failed")
            .description("Messages notification did not accept, so nobody received them")
            .register(meters);
  }

  @Override
  public void verifyEmail(UUID accountId, EmailAddress to, String link) {
    send("verify_email", accountId, to, link);
  }

  @Override
  public void alreadyRegistered(UUID accountId, EmailAddress to) {
    send("already_registered", accountId, to, null);
  }

  @Override
  public void signInLocked(UUID accountId, EmailAddress to) {
    send("sign_in_locked", accountId, to, null);
  }

  @Override
  public void resetPassword(UUID accountId, EmailAddress to, String link) {
    send("reset_password", accountId, to, link);
  }

  @Override
  public void passwordChanged(UUID accountId, EmailAddress to) {
    send("password_changed", accountId, to, null);
  }

  /** Waits for the calls under way, each of which has a timeout. */
  @Override
  public void close() {
    sender.close();
  }

  private void send(String type, UUID accountId, EmailAddress to, String link) {
    sender.execute(() -> call(type, accountId, to, link));
  }

  private void call(String type, UUID accountId, EmailAddress to, String link) {
    try {
      Map<String, String> body = new LinkedHashMap<>();
      body.put("account_id", accountId.toString());
      body.put("type", type);
      body.put("email", to.value());
      if (link != null) {
        body.put("link", link);
      }
      HttpResponse<Void> response =
          http.send(
              HttpRequest.newBuilder(endpoint)
                  .timeout(timeout)
                  .header("Authorization", "Bearer " + serviceToken.get())
                  .header("Content-Type", "application/json")
                  .POST(HttpRequest.BodyPublishers.ofString(JSON.writeValueAsString(body)))
                  .build(),
              HttpResponse.BodyHandlers.discarding());
      if (response.statusCode() != 202) {
        failed(type, accountId, "status " + response.statusCode());
      }
    } catch (InterruptedException e) {
      Thread.currentThread().interrupt();
      failed(type, accountId, "interrupted");
    } catch (Exception e) {
      failed(type, accountId, e.getClass().getSimpleName());
    }
  }

  /** Never the address or the link. */
  private void failed(String type, UUID accountId, String why) {
    failed.increment();
    log.warn("{} for account {} was not sent: {}", type, accountId, why);
  }
}

package org.bibliotheca.auth.config;

import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * auth's settings (application.yaml).
 *
 * @param issuer the {@code iss} of every token auth signs
 * @param masterKey encrypts the secrets auth stores (ADR 0021); from a Secret, never from Git
 * @param keys signing key rotation
 * @param webUrl the web app, for the links in emails
 * @param breachedPasswordsUrl the Have I Been Pwned range API, ending in {@code /range/}
 * @param notificationUrl the notification service, which sends messages to people
 * @param devMailbox keep messages in memory for {@code GET /v1/dev/mailbox} instead of sending
 *     them; local only
 * @param serviceClients the services that may ask for a service token, by name
 */
@ConfigurationProperties("bibliotheca.auth")
public record AuthProperties(
    String issuer,
    String masterKey,
    Keys keys,
    String webUrl,
    String breachedPasswordsUrl,
    String notificationUrl,
    boolean devMailbox,
    Map<String, ServiceClient> serviceClients) {

  public AuthProperties {
    serviceClients = serviceClients == null ? Map.of() : Map.copyOf(serviceClients);
  }

  /**
   * A service that may ask for a token (ADR 0024).
   *
   * @param secretHashes SHA-256 in hex of each secret that works now; empty means no tokens
   * @param mayCall the services it may call
   */
  public record ServiceClient(List<String> secretHashes, List<String> mayCall) {
    public ServiceClient {
      secretHashes = secretHashes == null ? List.of() : List.copyOf(secretHashes);
      mayCall = mayCall == null ? List.of() : List.copyOf(mayCall);
    }
  }

  /**
   * @param signingPeriod how long one key signs
   * @param publishLead how long a key is published before it signs
   * @param publishGrace how long a key stays published after it stops signing
   */
  public record Keys(Duration signingPeriod, Duration publishLead, Duration publishGrace) {}
}

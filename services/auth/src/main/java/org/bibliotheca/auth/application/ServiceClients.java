package org.bibliotheca.auth.application;

import java.security.MessageDigest;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.bibliotheca.auth.domain.SecretToken;

/**
 * The services that may ask for a service token, each with its own secret (ADR 0024). auth knows
 * only the SHA-256 hashes of the secrets, so its settings open nothing. A service may have two at
 * once, so a secret is replaced without an outage.
 */
public final class ServiceClients {

  /** Why no token was given. */
  public enum Refusal {
    SECRET_INVALID,
    AUDIENCE_NOT_ALLOWED
  }

  public static final class Refused extends RuntimeException {
    private final Refusal reason;

    Refused(Refusal reason) {
      super(reason.name());
      this.reason = reason;
    }

    public Refusal reason() {
      return reason;
    }
  }

  private record Client(List<byte[]> secretHashes, Set<String> audiences) {}

  private final Map<String, Client> clients = new HashMap<>();
  private final TokenIssuer tokens;

  public ServiceClients(TokenIssuer tokens) {
    this.tokens = tokens;
  }

  /**
   * @param secretHashes SHA-256 of each secret that works now, in hex; none means no tokens
   * @param audiences the only services it may call
   * @throws IllegalArgumentException for a hash that is not 64 hex digits; it is not shown, in case
   *     someone put the secret itself there
   */
  public ServiceClients add(String name, List<String> secretHashes, Set<String> audiences) {
    List<byte[]> hashes =
        secretHashes.stream()
            .map(String::strip)
            .filter(h -> !h.isEmpty())
            .map(h -> {
              if (!h.matches("[0-9a-fA-F]{64}")) {
                throw new IllegalArgumentException(
                    "a secret hash of service " + name + " is not a SHA-256 in hex");
              }
              return HexFormat.of().parseHex(h);
            })
            .toList();
    clients.put(name, new Client(hashes, Set.copyOf(audiences)));
    return this;
  }

  /**
   * @throws Refused the same way for an unknown service as for a wrong secret
   */
  public String token(String name, String secret, String audience) {
    Client client = clients.get(name);
    byte[] given = SecretToken.hash(secret);
    boolean matches = false;
    if (client != null) {
      for (byte[] hash : client.secretHashes()) {
        matches |= MessageDigest.isEqual(hash, given);
      }
    }
    if (!matches) {
      throw new Refused(Refusal.SECRET_INVALID);
    }
    if (!client.audiences().contains(audience)) {
      throw new Refused(Refusal.AUDIENCE_NOT_ALLOWED);
    }
    return tokens.issueForService(name, audience);
  }
}

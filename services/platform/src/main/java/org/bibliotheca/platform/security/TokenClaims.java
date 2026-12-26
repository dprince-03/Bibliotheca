package org.bibliotheca.platform.security;

import java.util.Optional;
import java.util.UUID;
import org.springframework.security.oauth2.jwt.Jwt;

/** The claims services rely on: {@code sub} is the account, {@code tenant_id} the tenant. */
public final class TokenClaims {

  public static final String TENANT_ID = "tenant_id";

  private TokenClaims() {}

  public static UUID accountId(Jwt jwt) {
    return UUID.fromString(jwt.getSubject());
  }

  public static Optional<UUID> tenantId(Jwt jwt) {
    return Optional.ofNullable(jwt.getClaimAsString(TENANT_ID)).map(UUID::fromString);
  }

  static boolean isUuid(String value) {
    if (value == null) {
      return false;
    }
    try {
      return UUID.fromString(value).toString().equalsIgnoreCase(value);
    } catch (IllegalArgumentException e) {
      return false;
    }
  }
}

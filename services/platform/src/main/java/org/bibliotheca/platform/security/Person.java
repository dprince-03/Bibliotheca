package org.bibliotheca.platform.security;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.platform.rules.Refused;
import org.springframework.security.authentication.InsufficientAuthenticationException;
import org.springframework.security.oauth2.jwt.Jwt;

/**
 * Who asks, as auth's token says: the account, and the organisation they switched to with the roles
 * they hold there. auth puts roles in a token only after two-step sign-in where it is required.
 *
 * @param tenantId null when they are not acting for an organisation
 */
public record Person(UUID accountId, UUID tenantId, Set<String> roles) {

  public static final String ROLES = "roles";

  /**
   * @param token null on a public path when nobody signed in, which is answered 401
   */
  public static Person of(Jwt token) {
    if (token == null) {
      throw new InsufficientAuthenticationException("no token");
    }
    List<String> roles = token.getClaimAsStringList(ROLES);
    return new Person(
        TokenClaims.accountId(token),
        TokenClaims.tenantId(token).orElse(null),
        roles == null ? Set.of() : Set.copyOf(roles));
  }

  public boolean has(Set<String> anyOf) {
    return !Collections.disjoint(roles, anyOf);
  }

  /** Refuses anyone who holds none of these roles in the organisation they switched to. */
  public Person as(Set<String> anyOf) {
    if (tenantId == null || !has(anyOf)) {
      throw Refused.forbidden();
    }
    return this;
  }
}

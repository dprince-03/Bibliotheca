package org.bibliotheca.platform.security;

import java.util.List;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;

/**
 * Checks service tokens for {@code /v1/internal/**}. The platform makes its own from the key set's
 * URL; auth, which holds the keys, declares one as a bean. A type of its own, so it is never taken
 * for the decoder of people's tokens.
 */
public record ServiceTokenDecoder(JwtDecoder decoder) {

  /**
   * The rules for who may call: the token names this service as its audience and a listed caller as
   * its {@code sub}. Issuer and expiry are checked besides.
   *
   * @throws IllegalStateException if a person's token would pass
   */
  public static OAuth2TokenValidator<Jwt> callers(PlatformSecurityProperties properties) {
    String audience = properties.serviceAudience();
    if (audience == null || audience.isBlank() || audience.equals(properties.audience())) {
      throw new IllegalStateException(
          "bibliotheca.security.service-audience must be set and differ from audience:"
              + " a person's token would open internal paths");
    }
    return new DelegatingOAuth2TokenValidator<>(
        List.of(
            new JwtClaimValidator<List<String>>(
                JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience)),
            new JwtClaimValidator<String>(
                JwtClaimNames.SUB,
                sub -> sub != null && properties.serviceCallers().contains(sub))));
  }
}

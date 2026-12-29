package org.bibliotheca.auth.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.application.SigningKeys;
import org.bibliotheca.platform.security.PlatformSecurityProperties;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.core.OAuth2TokenValidatorResult;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimNames;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;

/**
 * auth checks tokens against its own keys in memory, not over HTTP like other services. The checks
 * are the platform library's (signature, expiry, audience, UUIDs in sub and tenant_id), and the
 * issuer is always checked, because auth is the issuer.
 */
@Configuration(proxyBeanMethods = false)
class TokenCheckConfig {

  @Bean
  JwtDecoder jwtDecoder(
      SigningKeys keys, AuthProperties auth, PlatformSecurityProperties platform) {
    DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
    processor.setJWSKeySelector(
        new JWSVerificationKeySelector<>(
            JWSAlgorithm.RS256, (selector, context) -> selector.select(keys.published())));
    NimbusJwtDecoder decoder = new NimbusJwtDecoder(processor);
    OAuth2TokenValidator<Jwt> tenant =
        jwt -> {
          String value = jwt.getClaimAsString(TokenClaims.TENANT_ID);
          return value == null || isUuid(value)
              ? OAuth2TokenValidatorResult.success()
              : OAuth2TokenValidatorResult.failure(
                  new OAuth2Error("invalid_token", "tenant_id must be a UUID", null));
        };
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            List.of(
                JwtValidators.createDefaultWithIssuer(auth.issuer()),
                new JwtClaimValidator<List<String>>(
                    JwtClaimNames.AUD, aud -> aud != null && aud.contains(platform.audience())),
                new JwtClaimValidator<String>(JwtClaimNames.SUB, TokenCheckConfig::isUuid),
                tenant)));
    return decoder;
  }

  private static boolean isUuid(String value) {
    try {
      return value != null && UUID.fromString(value).toString().equalsIgnoreCase(value);
    } catch (IllegalArgumentException e) {
      return false;
    }
  }
}

package org.bibliotheca.platform.security;

import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * The token check (docs/API.md, docs/SECURITY_AND_PRIVACY.md).
 *
 * @param jwkSetUri auth's key set; required
 * @param audience the audience this service accepts; required
 * @param issuer the issuer tokens must name; checked only when set
 * @param publicPaths paths that need no token, as Spring path patterns; health is always public
 */
@ConfigurationProperties("bibliotheca.security")
public record PlatformSecurityProperties(
    String jwkSetUri, String audience, String issuer, List<String> publicPaths) {

  public PlatformSecurityProperties {
    publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
  }
}

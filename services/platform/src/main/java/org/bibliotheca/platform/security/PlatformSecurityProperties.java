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
 * @param serviceAudience the audience of service tokens for this service's {@code /v1/internal/**},
 *     such as its own name; internal paths are closed to everyone when it is not set
 * @param serviceCallers the services that may call {@code /v1/internal/**}, by name
 */
@ConfigurationProperties("bibliotheca.security")
public record PlatformSecurityProperties(
    String jwkSetUri,
    String audience,
    String issuer,
    List<String> publicPaths,
    String serviceAudience,
    List<String> serviceCallers) {

  public PlatformSecurityProperties {
    publicPaths = publicPaths == null ? List.of() : List.copyOf(publicPaths);
    serviceCallers = serviceCallers == null ? List.of() : List.copyOf(serviceCallers);
  }
}

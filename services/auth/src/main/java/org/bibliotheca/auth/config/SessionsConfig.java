package org.bibliotheca.auth.config;

import java.time.Clock;
import org.bibliotheca.auth.application.SigningKeys;
import org.bibliotheca.auth.application.TokenIssuer;
import org.bibliotheca.auth.domain.SessionPolicy;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.bibliotheca.platform.security.PlatformSecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Token and session lifetimes, and sign-in throttling (proposed 2026-12-29). */
@Configuration(proxyBeanMethods = false)
class SessionsConfig {

  @Bean
  SessionPolicy sessionPolicy() {
    return SessionPolicy.DEFAULT;
  }

  @Bean
  SignInThrottle signInThrottle() {
    return SignInThrottle.DEFAULT;
  }

  @Bean
  TokenIssuer tokenIssuer(
      SigningKeys keys,
      SessionPolicy policy,
      AuthProperties auth,
      PlatformSecurityProperties platform,
      Clock clock) {
    return new TokenIssuer(keys, policy, auth.issuer(), platform.audience(), clock);
  }
}

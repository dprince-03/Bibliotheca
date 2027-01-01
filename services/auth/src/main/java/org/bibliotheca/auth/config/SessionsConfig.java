package org.bibliotheca.auth.config;

import java.time.Clock;
import org.bibliotheca.auth.application.AuditTrail;
import org.bibliotheca.auth.application.Credentials;
import org.bibliotheca.auth.application.MfaFactors;
import org.bibliotheca.auth.application.PasswordHasher;
import org.bibliotheca.auth.application.SessionStore;
import org.bibliotheca.auth.application.SignInFailures;
import org.bibliotheca.auth.application.SigningKeys;
import org.bibliotheca.auth.application.TokenIssuer;
import org.bibliotheca.auth.application.TrustedDevices;
import org.bibliotheca.auth.application.TwoStep;
import org.bibliotheca.auth.domain.SessionPolicy;
import org.bibliotheca.auth.domain.SignInThrottle;
import org.bibliotheca.platform.security.PlatformSecurityProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.support.TransactionTemplate;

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

  /** The app name people see in their authenticator app. */
  @Bean
  TwoStep twoStep(
      MfaFactors factors,
      Credentials credentials,
      PasswordHasher hasher,
      SessionStore sessions,
      TrustedDevices devices,
      SignInFailures failures,
      SignInThrottle throttle,
      AuditTrail audit,
      TransactionTemplate transactions,
      Clock clock) {
    return new TwoStep(
        factors,
        credentials,
        hasher,
        sessions,
        devices,
        failures,
        throttle,
        audit,
        transactions,
        clock,
        "Bibliotheca");
  }
}

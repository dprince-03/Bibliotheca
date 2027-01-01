package org.bibliotheca.auth.config;

import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.proc.JWSVerificationKeySelector;
import com.nimbusds.jose.proc.SecurityContext;
import com.nimbusds.jwt.proc.DefaultJWTProcessor;
import java.util.Set;
import org.bibliotheca.auth.application.ServiceClients;
import org.bibliotheca.auth.application.SigningKeys;
import org.bibliotheca.auth.application.TokenIssuer;
import org.bibliotheca.platform.security.PlatformSecurityProperties;
import org.bibliotheca.platform.security.ServiceTokenDecoder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.core.DelegatingOAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.JwtValidators;
import org.springframework.security.oauth2.jwt.NimbusJwtDecoder;
import org.springframework.security.web.SecurityFilterChain;

/** Tokens for calls between services (ADR 0024): giving them out, and checking those sent here. */
@Configuration(proxyBeanMethods = false)
class ServiceTokensConfig {

  @Bean
  ServiceClients serviceClients(AuthProperties properties, TokenIssuer tokens) {
    ServiceClients clients = new ServiceClients(tokens);
    properties
        .serviceClients()
        .forEach((name, c) -> clients.add(name, c.secretHashes(), Set.copyOf(c.mayCall())));
    return clients;
  }

  /**
   * The one internal path that takes no token, because it gives the first one: the controller
   * checks the service's secret. Before the platform's chain for internal paths, which is order 1.
   */
  @Bean
  @Order(0)
  SecurityFilterChain serviceTokensFilterChain(HttpSecurity http) throws Exception {
    return http.securityMatcher("/v1/internal/service-tokens")
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(a ->
            a.requestMatchers(HttpMethod.POST, "/v1/internal/service-tokens")
                .permitAll()
                .anyRequest()
                .denyAll())
        .build();
  }

  /** With the keys in memory, like TokenCheckConfig: auth does not call itself over HTTP. */
  @Bean
  ServiceTokenDecoder serviceTokenDecoder(
      SigningKeys keys, AuthProperties auth, PlatformSecurityProperties platform) {
    DefaultJWTProcessor<SecurityContext> processor = new DefaultJWTProcessor<>();
    processor.setJWSKeySelector(
        new JWSVerificationKeySelector<>(
            JWSAlgorithm.RS256, (selector, context) -> selector.select(keys.published())));
    NimbusJwtDecoder decoder = new NimbusJwtDecoder(processor);
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            JwtValidators.createDefaultWithIssuer(auth.issuer()),
            ServiceTokenDecoder.callers(platform)));
    return new ServiceTokenDecoder(decoder);
  }
}

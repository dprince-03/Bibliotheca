package org.bibliotheca.platform.security;

import java.util.ArrayList;
import java.util.List;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.boot.autoconfigure.AutoConfiguration;
import org.springframework.boot.autoconfigure.condition.ConditionalOnClass;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnWebApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.security.autoconfigure.UserDetailsServiceAutoConfiguration;
import org.springframework.boot.security.autoconfigure.actuate.web.servlet.ManagementWebSecurityAutoConfiguration;
import org.springframework.boot.security.autoconfigure.web.servlet.ServletWebSecurityAutoConfiguration;
import org.springframework.boot.security.oauth2.server.resource.autoconfigure.OAuth2ResourceServerAutoConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.core.annotation.Order;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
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
import org.springframework.security.oauth2.server.resource.web.authentication.BearerTokenAuthenticationFilter;
import org.springframework.security.web.AuthenticationEntryPoint;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.access.AccessDeniedHandler;
import org.springframework.web.servlet.HandlerExceptionResolver;

/**
 * Deny by default (docs/SECURITY_AND_PRIVACY.md): every path needs a valid token except health and
 * the paths a service lists as public. The gateway checks tokens too, but a service never relies on
 * that.
 */
@AutoConfiguration(
    before = {
      ServletWebSecurityAutoConfiguration.class,
      ManagementWebSecurityAutoConfiguration.class,
      OAuth2ResourceServerAutoConfiguration.class,
      UserDetailsServiceAutoConfiguration.class
    })
@ConditionalOnWebApplication(type = ConditionalOnWebApplication.Type.SERVLET)
@ConditionalOnClass({
  SecurityFilterChain.class,
  JwtDecoder.class,
  BearerTokenAuthenticationFilter.class
})
@EnableConfigurationProperties(PlatformSecurityProperties.class)
@EnableWebSecurity
public class PlatformSecurityAutoConfiguration {

  private static final String[] ALWAYS_PUBLIC = {
    "/healthz", "/readyz", "/actuator/health/**", "/actuator/prometheus", "/error"
  };

  @Bean
  @ConditionalOnMissingBean
  JwtDecoder platformJwtDecoder(PlatformSecurityProperties properties) {
    require(properties.jwkSetUri(), "bibliotheca.security.jwk-set-uri");
    require(properties.audience(), "bibliotheca.security.audience");
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri()).build();
    decoder.setJwtValidator(validator(properties));
    return decoder;
  }

  /** Signature and expiry (with 60 seconds of skew), audience, and UUIDs in sub and tenant_id. */
  static OAuth2TokenValidator<Jwt> validator(PlatformSecurityProperties properties) {
    List<OAuth2TokenValidator<Jwt>> validators = new ArrayList<>();
    validators.add(issuerAndTimes(properties));
    validators.add(
        new JwtClaimValidator<List<String>>(
            JwtClaimNames.AUD, aud -> aud != null && aud.contains(properties.audience())));
    validators.add(new JwtClaimValidator<String>(JwtClaimNames.SUB, TokenClaims::isUuid));
    // Optional: reader tokens have no tenant. JwtClaimValidator would refuse a missing claim.
    validators.add(jwt -> {
      String tenant = jwt.getClaimAsString(TokenClaims.TENANT_ID);
      return tenant == null || TokenClaims.isUuid(tenant)
          ? OAuth2TokenValidatorResult.success()
          : OAuth2TokenValidatorResult.failure(
              new OAuth2Error("invalid_token", "tenant_id must be a UUID", null));
    });
    return new DelegatingOAuth2TokenValidator<>(validators);
  }

  /**
   * Calls between services (docs/API.md): {@code /v1/internal/**} takes only a service token, which
   * names this service as its audience and a listed caller as its {@code sub}. A person's token has
   * another audience, so it never works here. Closed to everyone in a service that sets no service
   * audience.
   */
  @Bean
  @Order(1)
  SecurityFilterChain platformInternalFilterChain(
      HttpSecurity http,
      PlatformSecurityProperties properties,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver)
      throws Exception {
    AuthenticationEntryPoint entryPoint =
        (request, response, ex) -> resolver.resolveException(request, response, null, ex);
    AccessDeniedHandler deniedHandler =
        (request, response, ex) -> resolver.resolveException(request, response, null, ex);
    http.securityMatcher("/v1/internal/**")
        .csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .exceptionHandling(
            e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler));
    String audience = properties.serviceAudience();
    if (audience == null || audience.isBlank()) {
      return http.authorizeHttpRequests(auth -> auth.anyRequest().denyAll()).build();
    }
    JwtDecoder decoder = serviceTokenDecoder(properties);
    return http.authorizeHttpRequests(auth -> auth.anyRequest().authenticated())
        .oauth2ResourceServer(
            o -> o.jwt(jwt -> jwt.decoder(decoder)).authenticationEntryPoint(entryPoint))
        .build();
  }

  private static JwtDecoder serviceTokenDecoder(PlatformSecurityProperties properties) {
    require(properties.jwkSetUri(), "bibliotheca.security.jwk-set-uri");
    String audience = properties.serviceAudience();
    if (audience.equals(properties.audience())) {
      throw new IllegalStateException(
          "bibliotheca.security.service-audience must differ from audience:"
              + " a person's token would open internal paths");
    }
    NimbusJwtDecoder decoder = NimbusJwtDecoder.withJwkSetUri(properties.jwkSetUri()).build();
    decoder.setJwtValidator(
        new DelegatingOAuth2TokenValidator<>(
            List.of(
                issuerAndTimes(properties),
                new JwtClaimValidator<List<String>>(
                    JwtClaimNames.AUD, aud -> aud != null && aud.contains(audience)),
                new JwtClaimValidator<String>(
                    JwtClaimNames.SUB,
                    sub -> sub != null && properties.serviceCallers().contains(sub)))));
    return decoder;
  }

  private static OAuth2TokenValidator<Jwt> issuerAndTimes(PlatformSecurityProperties properties) {
    return properties.issuer() == null || properties.issuer().isBlank()
        ? JwtValidators.createDefault()
        : JwtValidators.createDefaultWithIssuer(properties.issuer());
  }

  /** A service may replace this with its own bean of the same name. */
  @Bean
  @ConditionalOnMissingBean(name = "platformSecurityFilterChain")
  SecurityFilterChain platformSecurityFilterChain(
      HttpSecurity http,
      PlatformSecurityProperties properties,
      @Qualifier("handlerExceptionResolver") HandlerExceptionResolver resolver)
      throws Exception {
    AuthenticationEntryPoint entryPoint =
        (request, response, ex) -> resolver.resolveException(request, response, null, ex);
    AccessDeniedHandler deniedHandler =
        (request, response, ex) -> resolver.resolveException(request, response, null, ex);
    String[] publicPaths = properties.publicPaths().toArray(String[]::new);
    http.csrf(csrf -> csrf.disable())
        .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
        .authorizeHttpRequests(auth ->
            auth.requestMatchers(ALWAYS_PUBLIC)
                .permitAll()
                .requestMatchers(publicPaths)
                .permitAll()
                .anyRequest()
                .authenticated())
        .oauth2ResourceServer(o -> o.jwt(jwt -> {}).authenticationEntryPoint(entryPoint))
        .exceptionHandling(
            e -> e.authenticationEntryPoint(entryPoint).accessDeniedHandler(deniedHandler))
        .addFilterAfter(new CallerContextFilter(), BearerTokenAuthenticationFilter.class);
    return http.build();
  }

  @Bean
  SecurityProblemHandler platformSecurityProblemHandler() {
    return new SecurityProblemHandler();
  }

  private static void require(String value, String name) {
    if (value == null || value.isBlank()) {
      throw new IllegalStateException(name + " must be set: services check every token themselves");
    }
  }
}

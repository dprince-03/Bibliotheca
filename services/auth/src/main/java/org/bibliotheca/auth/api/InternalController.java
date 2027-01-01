package org.bibliotheca.auth.api;

import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.UUID;
import org.bibliotheca.auth.application.Credentials;
import org.bibliotheca.auth.application.ServiceClients;
import org.bibliotheca.auth.application.ServiceClients.Refused;
import org.bibliotheca.auth.application.TokenIssuer;
import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RestController;

/** For other services only. The gateway routes nothing here. */
@RestController
class InternalController {

  record TokenRequest(@NotBlank String audience) {}

  record ServiceToken(String accessToken, String tokenType, long expiresIn) {

    /** The token stays out of logs. */
    @Override
    public String toString() {
      return "ServiceToken[expiresIn=" + expiresIn + "]";
    }
  }

  record EmailAddressBody(String email, boolean verified) {

    /** The address stays out of logs. */
    @Override
    public String toString() {
      return "EmailAddressBody[verified=" + verified + "]";
    }
  }

  private final ServiceClients clients;
  private final TokenIssuer tokens;
  private final Credentials credentials;
  private final Counter refused;

  InternalController(
      ServiceClients clients, TokenIssuer tokens, Credentials credentials, MeterRegistry meters) {
    this.clients = clients;
    this.tokens = tokens;
    this.credentials = credentials;
    this.refused =
        Counter.builder("auth.service_tokens.refused")
            .description("Services refused a token: a wrong secret, or a service they may not call")
            .register(meters);
  }

  /** A token for one service to call another (ADR 0024). The name and secret come as HTTP Basic. */
  @PostMapping("/v1/internal/service-tokens")
  ResponseEntity<ServiceToken> token(
      @RequestHeader(name = HttpHeaders.AUTHORIZATION, required = false) String authorization,
      @Valid @RequestBody TokenRequest body) {
    String[] given = basic(authorization);
    try {
      return ResponseEntity.ok()
          .cacheControl(CacheControl.noStore())
          .body(
              new ServiceToken(
                  clients.token(given[0], given[1], body.audience()),
                  "Bearer",
                  tokens.serviceTokenSeconds()));
    } catch (Refused e) {
      refused.increment();
      throw switch (e.reason()) {
        case SECRET_INVALID -> secretInvalid();
        case AUDIENCE_NOT_ALLOWED ->
            new ProblemException(
                403, "AUDIENCE_NOT_ALLOWED", "Not allowed", "This service may not call that one.");
      };
    }
  }

  /** The address to write to (ADR 0023). Needs a service token from a listed caller. */
  @GetMapping("/v1/internal/accounts/{accountId}/email-address")
  ResponseEntity<EmailAddressBody> emailAddress(@PathVariable UUID accountId) {
    return credentials
        .byAccount(accountId)
        .map(c ->
            ResponseEntity.ok()
                .cacheControl(CacheControl.noStore())
                .body(new EmailAddressBody(c.email().value(), c.verifiedAt() != null)))
        .orElseThrow(() ->
            new ProblemException(
                404, "ACCOUNT_NOT_FOUND", "No such account", "No account has this ID."));
  }

  private static String[] basic(String authorization) {
    if (authorization != null && authorization.regionMatches(true, 0, "Basic ", 0, 6)) {
      try {
        String pair =
            new String(
                Base64.getDecoder().decode(authorization.substring(6).strip()),
                StandardCharsets.UTF_8);
        int colon = pair.indexOf(':');
        if (colon > 0) {
          return new String[] {pair.substring(0, colon), pair.substring(colon + 1)};
        }
      } catch (IllegalArgumentException e) {
        // not base64: refused below
      }
    }
    throw secretInvalid();
  }

  private static ProblemException secretInvalid() {
    return new ProblemException(
        401, "SERVICE_SECRET_INVALID", "Not accepted", "The service name or secret is wrong.");
  }
}

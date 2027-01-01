package org.bibliotheca.auth.application;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.domain.SessionPolicy;
import org.bibliotheca.platform.ids.Ids;

/**
 * Signs access tokens (docs/API.md, "Authentication"). Claims: {@code sub} the account, {@code sid}
 * the session, {@code email_verified}, and {@code amr} how the person proved who they are. Roles
 * and {@code tenant_id} come with role switching (ACC-10).
 */
public final class TokenIssuer {

  private static final Duration SERVICE_TOKEN = Duration.ofMinutes(1);

  private final SigningKeys keys;
  private final SessionPolicy policy;
  private final String issuer;
  private final String audience;
  private final Clock clock;

  public TokenIssuer(
      SigningKeys keys, SessionPolicy policy, String issuer, String audience, Clock clock) {
    this.keys = keys;
    this.policy = policy;
    this.issuer = issuer;
    this.audience = audience;
    this.clock = clock;
  }

  public long serviceTokenSeconds() {
    return SERVICE_TOKEN.toSeconds();
  }

  public long lifetimeSeconds() {
    return policy.accessToken().toSeconds();
  }

  /**
   * @param twoStep whether the session passed two-step sign-in; {@code amr} then holds {@code otp}
   *     and {@code mfa} (RFC 8176), which staff roles need
   * @param tenantId the tenant the token acts for, or null to act as a reader
   * @param roles the account's roles in that tenant; empty for a reader
   */
  public String issue(
      UUID accountId,
      UUID sessionId,
      boolean emailVerified,
      boolean twoStep,
      UUID tenantId,
      List<String> roles) {
    Instant now = clock.instant();
    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject(accountId.toString())
            .audience(audience)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plus(policy.accessToken())))
            .jwtID(Ids.newId().toString())
            .claim("sid", sessionId.toString())
            .claim("email_verified", emailVerified)
            .claim("amr", twoStep ? List.of("pwd", "otp", "mfa") : List.of("pwd"))
            .claim("roles", List.copyOf(roles))
            .claim("tenant_id", tenantId == null ? null : tenantId.toString())
            .build();
    return sign(claims);
  }

  /**
   * A service token (docs/API.md), for one service calling another's {@code /v1/internal} paths. It
   * names the called service as its audience, so it opens nothing else, and lasts a minute.
   */
  public String issueForService(String caller, String service) {
    Instant now = clock.instant();
    return sign(
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject(caller)
            .audience(service)
            .issueTime(Date.from(now))
            .expirationTime(Date.from(now.plus(SERVICE_TOKEN)))
            .jwtID(Ids.newId().toString())
            .build());
  }

  private String sign(JWTClaimsSet claims) {
    RSAKey key =
        keys.signingKey().orElseThrow(() -> new IllegalStateException("no signing key yet"));
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(key.getKeyID())
                .type(JOSEObjectType.JWT)
                .build(),
            claims);
    try {
      jwt.sign(new RSASSASigner(key));
    } catch (JOSEException e) {
      throw new IllegalStateException("could not sign a token", e);
    }
    return jwt.serialize();
  }
}

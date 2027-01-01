package org.bibliotheca.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.nimbusds.jose.JOSEObjectType;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.sql.Timestamp;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.stream.IntStream;
import org.bibliotheca.auth.application.SigningKeys;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.security.oauth2.jwt.JwtException;

/** Signing keys: the key set, rotation, encryption at rest, and auth's own token check. */
class SigningKeysTest extends IntegrationTest {

  @Autowired SigningKeys keys;
  @Autowired JdbcTemplate jdbc;
  @Autowired JwtDecoder decoder;

  @AfterEach
  void backToNow() {
    CLOCK.reset();
    jdbc.update("delete from signing_keys");
    keys.rotate();
  }

  @Test
  void servesPublicKeysOnlyWithCaching() throws Exception {
    HttpResponse<String> response = get("/v1/jwks");

    assertThat(response.statusCode()).isEqualTo(200);
    assertThat(response.headers().firstValue("Cache-Control")).hasValue("max-age=300, public");
    JWKSet set = JWKSet.parse(response.body());
    assertThat(set.getKeys()).hasSize(1);
    RSAKey key = set.getKeys().getFirst().toRSAKey();
    assertThat(key.isPrivate()).isFalse();
    assertThat(key.getAlgorithm()).isEqualTo(JWSAlgorithm.RS256);
    assertThat(key.getKeyID()).isEqualTo(keys.signingKey().orElseThrow().getKeyID());
    assertThat(response.body()).doesNotContain("\"d\"", "\"p\"", "\"q\"");
  }

  @Test
  void keepsPrivateKeysSealed() {
    List<Map<String, Object>> rows =
        jdbc.queryForList("select public_jwk::text as pub, private_jwk_sealed from signing_keys");

    assertThat(rows).hasSize(1);
    byte[] sealed = (byte[]) rows.getFirst().get("private_jwk_sealed");
    assertThat(sealed[0]).isEqualTo((byte) 1);
    // Long enough not to turn up by chance: sealed bytes are random, and "RSA" alone did once.
    assertThat(new String(sealed, StandardCharsets.ISO_8859_1))
        .doesNotContain("\"d\":\"", "\"kty\":\"RSA\"", keys.signingKey().orElseThrow().getKeyID());
    assertThat((String) rows.getFirst().get("pub")).doesNotContain("\"d\"");
  }

  @Test
  void publishesTheNextKeyADayBeforeItSignsThenDropsTheOldOne() throws Exception {
    String first = keys.signingKey().orElseThrow().getKeyID();

    CLOCK.advance(Duration.ofDays(89).plusHours(1)); // less than a day before the handover
    keys.rotate();
    assertThat(published()).hasSize(2).contains(first);
    assertThat(keys.signingKey().orElseThrow().getKeyID()).isEqualTo(first);
    String second = published().stream().filter(k -> !k.equals(first)).findFirst().orElseThrow();
    assertThat(signFrom(second)).isEqualTo(signUntil(first));

    CLOCK.advance(Duration.ofHours(23)); // past the handover: the new key signs
    keys.rotate();
    assertThat(keys.signingKey().orElseThrow().getKeyID()).isEqualTo(second);
    assertThat(published()).contains(first, second);

    CLOCK.advance(Duration.ofDays(1)); // past the grace: the old key is gone
    keys.rotate();
    assertThat(published()).containsExactly(second);
    assertThat(jdbc.queryForObject("select count(*) from signing_keys", Long.class)).isEqualTo(1);
  }

  @Test
  void replicasRotatingTogetherMakeOneKey() {
    for (int round = 0; round < 5; round++) {
      jdbc.update("delete from signing_keys");

      CompletableFuture.allOf(
              IntStream.range(0, 6)
                  .mapToObj(i -> CompletableFuture.runAsync(keys::rotate))
                  .toArray(CompletableFuture[]::new))
          .join();

      assertThat(jdbc.queryForObject("select count(*) from signing_keys", Long.class))
          .as("round %d", round)
          .isEqualTo(1);
    }
  }

  @Test
  void acceptsItsOwnTokensOnly() throws Exception {
    String account = UUID.randomUUID().toString();
    assertThat(decoder.decode(token(keys.signingKey().orElseThrow(), "https://auth.test", account)))
        .satisfies(jwt -> assertThat(jwt.getSubject()).isEqualTo(account));

    RSAKey stranger =
        new com.nimbusds.jose.jwk.gen.RSAKeyGenerator(2048)
            .keyID(keys.signingKey().orElseThrow().getKeyID())
            .generate();
    assertThatThrownBy(() -> decoder.decode(token(stranger, "https://auth.test", account)))
        .isInstanceOf(JwtException.class);
    assertThatThrownBy(
            () -> decoder.decode(token(keys.signingKey().orElseThrow(), "https://evil", account)))
        .isInstanceOf(JwtException.class);
  }

  private List<String> published() throws Exception {
    return JWKSet.parse(get("/v1/jwks").body()).getKeys().stream().map(k -> k.getKeyID()).toList();
  }

  private Instant signFrom(String kid) {
    return jdbc.queryForObject(
            "select sign_from from signing_keys where kid = ?::uuid", Timestamp.class, kid)
        .toInstant();
  }

  private Instant signUntil(String kid) {
    return jdbc.queryForObject(
            "select sign_until from signing_keys where kid = ?::uuid", Timestamp.class, kid)
        .toInstant();
  }

  private static String token(RSAKey key, String issuer, String subject) throws Exception {
    JWTClaimsSet claims =
        new JWTClaimsSet.Builder()
            .issuer(issuer)
            .subject(subject)
            .audience("test-audience")
            .expirationTime(Date.from(CLOCK.instant().plusSeconds(600)))
            .build();
    SignedJWT jwt =
        new SignedJWT(
            new JWSHeader.Builder(JWSAlgorithm.RS256)
                .keyID(key.getKeyID())
                .type(JOSEObjectType.JWT)
                .build(),
            claims);
    jwt.sign(new RSASSASigner(key));
    return jwt.serialize();
  }
}

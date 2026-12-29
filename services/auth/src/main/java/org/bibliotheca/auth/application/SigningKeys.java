package org.bibliotheca.auth.application;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.jwk.JWK;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jose.jwk.gen.RSAKeyGenerator;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import org.bibliotheca.auth.domain.KeyRotation;
import org.bibliotheca.auth.domain.KeySchedule;
import org.bibliotheca.auth.domain.RotationPolicy;
import org.bibliotheca.platform.ids.Ids;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.support.TransactionTemplate;

/**
 * The keys that sign access tokens, and the key set other services check them with. Keys are kept
 * in memory and read again every minute, so a key another replica made is used here too.
 */
@Service
public class SigningKeys {

  private static final Logger log = LoggerFactory.getLogger(SigningKeys.class);

  private final SigningKeyStore store;
  private final TransactionTemplate transactions;
  private final RotationPolicy policy;
  private final Clock clock;
  private volatile List<SigningKeyStore.StoredKey> keys = List.of();

  public SigningKeys(
      SigningKeyStore store, TransactionTemplate transactions, RotationPolicy policy, Clock clock) {
    this.store = store;
    this.transactions = transactions;
    this.policy = policy;
    this.clock = clock;
  }

  /**
   * Creates and deletes keys as the policy says, then reloads them. Safe on every replica: the time
   * is read only once the lock is held, so a replica that waited sees the key the other just made
   * as already signing, not as one that starts later.
   */
  public void rotate() {
    KeyRotation.Plan plan =
        transactions.execute(status -> {
          store.lockForRotation();
          Instant now = clock.instant();
          KeyRotation.Plan p = KeyRotation.plan(store.schedules(), now, policy, Ids::newId);
          p.create().forEach(schedule -> store.add(schedule, generate(schedule)));
          p.delete().forEach(store::delete);
          return p;
        });
    if (!plan.isEmpty()) {
      // Key IDs are not personal data.
      log.info(
          "signing keys rotated: created {}, deleted {}",
          plan.create().stream().map(KeySchedule::kid).toList(),
          plan.delete());
    }
    reload();
  }

  public void reload() {
    keys = List.copyOf(transactions.execute(status -> store.load()));
  }

  /** The private key to sign with now; empty only before the first rotation. */
  public Optional<RSAKey> signingKey() {
    Instant now = clock.instant();
    List<KeySchedule> schedules = keys.stream().map(SigningKeyStore.StoredKey::schedule).toList();
    return KeyRotation.current(schedules, now)
        .flatMap(current ->
            keys.stream()
                .filter(k -> k.schedule().kid().equals(current.kid()))
                .map(SigningKeyStore.StoredKey::key)
                .findFirst());
  }

  /** Public keys only: what {@code GET /v1/jwks} serves and tokens are checked against. */
  public JWKSet published() {
    Instant now = clock.instant();
    List<JWK> published =
        keys.stream()
            .filter(k -> k.schedule().publishedAt(now))
            .map(k -> (JWK) k.key().toPublicJWK())
            .toList();
    return new JWKSet(published);
  }

  private static RSAKey generate(KeySchedule schedule) {
    try {
      return new RSAKeyGenerator(2048)
          .keyID(schedule.kid().toString())
          .keyUse(KeyUse.SIGNATURE)
          .algorithm(JWSAlgorithm.RS256)
          .generate();
    } catch (JOSEException e) {
      throw new IllegalStateException("could not generate a signing key", e);
    }
  }
}

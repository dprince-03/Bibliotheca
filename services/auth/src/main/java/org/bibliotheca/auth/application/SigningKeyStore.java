package org.bibliotheca.auth.application;

import com.nimbusds.jose.jwk.RSAKey;
import java.util.List;
import java.util.UUID;
import org.bibliotheca.auth.domain.KeySchedule;

/** Where signing keys are kept. Private keys are encrypted at rest. */
public interface SigningKeyStore {

  /** A key with its private part, decrypted. */
  record StoredKey(KeySchedule schedule, RSAKey key) {}

  /** Waits until no other replica is rotating; held until the transaction ends. */
  void lockForRotation();

  List<KeySchedule> schedules();

  List<StoredKey> load();

  void add(KeySchedule schedule, RSAKey key);

  void delete(UUID kid);
}

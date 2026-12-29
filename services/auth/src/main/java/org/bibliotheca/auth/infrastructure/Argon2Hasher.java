package org.bibliotheca.auth.infrastructure;

import org.bibliotheca.auth.application.PasswordHasher;
import org.springframework.security.crypto.argon2.Argon2PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Argon2id with OWASP's first recommended settings: 19 MiB of memory, 2 passes, 1 thread. The
 * settings are stored in each hash, so they can be raised later and old hashes still match.
 */
@Component
class Argon2Hasher implements PasswordHasher {

  private final Argon2PasswordEncoder encoder = new Argon2PasswordEncoder(16, 32, 1, 19 * 1024, 2);

  @Override
  public String hash(String password) {
    return encoder.encode(password);
  }

  @Override
  public boolean matches(String password, String hash) {
    return encoder.matches(password, hash);
  }
}

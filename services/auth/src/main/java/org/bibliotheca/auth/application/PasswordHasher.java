package org.bibliotheca.auth.application;

import java.util.function.Supplier;

/** Argon2id (docs/SECURITY_AND_PRIVACY.md). Takes the password already normalised. */
public interface PasswordHasher {

  String hash(String password);

  boolean matches(String password, String hash);

  /**
   * Runs work that hashes, once there is room. Each hash needs much memory on purpose, so without a
   * limit a burst of sign-ins would use all of it and stop the service. Call it before opening a
   * transaction: waiting work must not hold a database connection.
   *
   * @throws org.bibliotheca.platform.problem.ProblemException 503 if there is no room in time
   */
  <T> T whenThereIsRoom(Supplier<T> work);
}

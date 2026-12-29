package org.bibliotheca.auth.application;

/** Argon2id (docs/SECURITY_AND_PRIVACY.md). Takes the password already normalised. */
public interface PasswordHasher {

  String hash(String password);

  boolean matches(String password, String hash);
}

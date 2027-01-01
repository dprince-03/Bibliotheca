package org.bibliotheca.auth.application;

import org.bibliotheca.auth.domain.SignInThrottle;

/**
 * Failed guesses, keyed by a SHA-256: of an address for passwords, never the address itself, and of
 * an account for two-step codes.
 */
public interface SignInFailures {

  /** The failures so far, locked until the transaction ends; {@code NONE} if there are none. */
  SignInThrottle.Failures lock(byte[] addressHash);

  void save(byte[] addressHash, SignInThrottle.Failures failures);

  void clear(byte[] addressHash);
}

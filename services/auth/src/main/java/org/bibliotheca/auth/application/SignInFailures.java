package org.bibliotheca.auth.application;

import org.bibliotheca.auth.domain.SignInThrottle;

/** Failed sign-ins per address, keyed by the SHA-256 of the address, never the address. */
public interface SignInFailures {

  /** The address's failures, locked until the transaction ends; {@code NONE} if there are none. */
  SignInThrottle.Failures lock(byte[] addressHash);

  void save(byte[] addressHash, SignInThrottle.Failures failures);

  void clear(byte[] addressHash);
}

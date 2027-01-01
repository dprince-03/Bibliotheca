package org.bibliotheca.auth.application;

/**
 * Work the caller must not wait for, because how long it takes would say something: a request for a
 * link takes longer when the address has an account.
 */
@FunctionalInterface
public interface Background {

  void run(Runnable work);
}

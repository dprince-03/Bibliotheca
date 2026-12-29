package org.bibliotheca.auth.application;

/** Whether a password is in a known breach (Have I Been Pwned, decided 2026-12-29). */
public interface BreachedPasswords {

  enum Result {
    BREACHED,
    NOT_FOUND,
    /** The check could not run; the caller goes on without it. */
    UNKNOWN
  }

  Result check(String password);
}

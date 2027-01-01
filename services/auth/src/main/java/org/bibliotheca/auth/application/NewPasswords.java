package org.bibliotheca.auth.application;

import org.bibliotheca.auth.domain.PasswordPolicy;

/**
 * The checks every new password passes, at sign-up and at reset (ACC-01, ACC-05): length, then the
 * breach list, then the hash. One place, so the two cannot drift apart.
 */
public final class NewPasswords {

  private final PasswordHasher hasher;
  private final BreachedPasswords breached;

  public NewPasswords(PasswordHasher hasher, BreachedPasswords breached) {
    this.hasher = hasher;
    this.breached = breached;
  }

  /**
   * @return the hash to store
   * @throws PasswordRefused if the password is too short, too long or breached
   */
  public String hash(String rawPassword) {
    PasswordPolicy.check(rawPassword)
        .ifPresent(problem -> {
          throw new PasswordRefused(
              problem.name(),
              problem == PasswordPolicy.Problem.PASSWORD_TOO_SHORT
                  ? "Use at least " + PasswordPolicy.MIN_LENGTH + " characters."
                  : "Use at most " + PasswordPolicy.MAX_LENGTH + " characters.");
        });
    String password = PasswordPolicy.normalise(rawPassword);
    if (breached.check(password) == BreachedPasswords.Result.BREACHED) {
      throw new PasswordRefused(
          "PASSWORD_BREACHED",
          "This password has appeared in a data breach. Choose a different one.");
    }
    return hasher.whenThereIsRoom(() -> hasher.hash(password));
  }
}

package org.bibliotheca.users.application;

/** A change to a profile or preferences that is not acceptable. The code is stable for clients. */
public final class ProfileRefused extends RuntimeException {

  private final String code;

  public ProfileRefused(String code, String message) {
    super(message, null, false, false);
    this.code = code;
  }

  public String code() {
    return code;
  }
}

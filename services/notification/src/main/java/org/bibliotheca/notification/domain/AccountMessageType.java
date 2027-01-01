package org.bibliotheca.notification.domain;

import java.util.Arrays;
import java.util.Optional;

/**
 * The messages auth hands over directly (ADR 0022). All are required: about the safety of the
 * account, so preferences and quiet hours never hold them back (NTF-02).
 */
public enum AccountMessageType {
  VERIFY_EMAIL("verify_email", true),
  ALREADY_REGISTERED("already_registered", false),
  SIGN_IN_LOCKED("sign_in_locked", false),
  RESET_PASSWORD("reset_password", true),
  PASSWORD_CHANGED("password_changed", false);

  private final String code;
  private final boolean hasLink;

  AccountMessageType(String code, boolean hasLink) {
    this.code = code;
    this.hasLink = hasLink;
  }

  public static Optional<AccountMessageType> of(String code) {
    return Arrays.stream(values()).filter(t -> t.code.equals(code)).findFirst();
  }

  /** Also the email template's code. */
  public String code() {
    return code;
  }

  public boolean hasLink() {
    return hasLink;
  }
}

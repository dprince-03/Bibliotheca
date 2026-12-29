package org.bibliotheca.users.domain;

import java.util.Locale;

/** An account's status (ACC-12). Stored in lower case. */
public enum AccountStatus {
  INVITED,
  ACTIVE,
  SUSPENDED,
  BEING_DELETED,
  DELETED;

  public String code() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static AccountStatus of(String code) {
    return valueOf(code.toUpperCase(Locale.ROOT));
  }
}

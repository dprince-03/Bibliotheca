package org.bibliotheca.borrow.domain;

import org.bibliotheca.platform.rules.Codes;

/** Where a copy is (BOK-05). */
public enum CopyStatus {
  AVAILABLE(true),
  RESERVED(false),
  ON_LOAN(false),
  OVERDUE(false),
  LOST(true),
  DAMAGED(true);

  private final boolean setByStaff;

  CopyStatus(boolean setByStaff) {
    this.setByStaff = setByStaff;
  }

  /** Whether a person sets it; the others follow from lending. */
  public boolean setByStaff() {
    return setByStaff;
  }

  public static CopyStatus of(String code) {
    return Codes.parse(CopyStatus.class, code, "STATUS_INVALID", "status");
  }

  public String code() {
    return Codes.of(this);
  }
}

package org.bibliotheca.library.domain;

/** Where a registration stands. Its plan is a separate status (LIB-03). */
public enum TenantStatus {
  DRAFT,
  SUBMITTED,
  IN_REVIEW,
  NEEDS_INFORMATION,
  APPROVED,
  REJECTED;

  /** The person who registers it can change it, and send it. */
  public boolean editable() {
    return this == DRAFT || this == NEEDS_INFORMATION;
  }

  /** Platform staff can decide it. */
  public boolean waiting() {
    return this == SUBMITTED || this == IN_REVIEW;
  }

  public String code() {
    return Codes.of(this);
  }

  public static TenantStatus parse(String code) {
    return Codes.parse(TenantStatus.class, code, "STATUS_INVALID", "The status");
  }
}

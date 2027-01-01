package org.bibliotheca.library.domain;

/**
 * The platform plans a library can choose, smallest first (LIB-04). Prices and the limits above
 * Community are not decided. Schools will have their own.
 */
public enum Plan {
  COMMUNITY(300, false),
  STARTER(null, true),
  GROWTH(null, true),
  NETWORK(null, true);

  private final Integer maxActiveMembers;
  private final boolean needsPayment;

  Plan(Integer maxActiveMembers, boolean needsPayment) {
    this.maxActiveMembers = maxActiveMembers;
    this.needsPayment = needsPayment;
  }

  /** Null while it is not decided. */
  public Integer maxActiveMembers() {
    return maxActiveMembers;
  }

  public boolean needsPayment() {
    return needsPayment;
  }

  public String code() {
    return Codes.of(this);
  }

  public static Plan parse(String code) {
    return Codes.parse(Plan.class, code, "PLAN_INVALID", "The plan");
  }
}

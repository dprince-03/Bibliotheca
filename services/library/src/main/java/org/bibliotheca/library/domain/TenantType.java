package org.bibliotheca.library.domain;

import java.util.List;

/** A tenant is an organisation (ADR 0007); authors' tenants are in the authors service. */
public enum TenantType {
  LIBRARY(List.of("manager", "librarian")),
  SCHOOL(List.of("school_librarian", "teacher"));

  private final List<String> invitableRoles;

  TenantType(List<String> invitableRoles) {
    this.invitableRoles = invitableRoles;
  }

  /** The roles its owner can invite people to. Owners themselves are never invited. */
  public List<String> invitableRoles() {
    return invitableRoles;
  }

  /** Whether the public can find it. Schools hold children's classes, so they are not listed. */
  public boolean listed() {
    return this == LIBRARY;
  }

  public String code() {
    return Codes.of(this);
  }

  public static TenantType parse(String code) {
    return Codes.parse(TenantType.class, code, "TYPE_INVALID", "The type");
  }
}

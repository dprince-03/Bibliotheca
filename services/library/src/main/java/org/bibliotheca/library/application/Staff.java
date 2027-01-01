package org.bibliotheca.library.application;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.library.application.Refused.Kind;

/**
 * A person working for one organisation, as their token says: auth puts in it the roles they hold
 * there, and only after two-step sign-in.
 */
public record Staff(UUID accountId, UUID tenantId, Set<String> roles) {

  private static final Set<String> OWNERS = Set.of("library_owner", "school_admin");
  private static final Set<String> MANAGERS = Set.of("library_owner", "school_admin", "manager");
  private static final Set<String> ALL =
      Set.of(
          "library_owner", "manager", "librarian", "school_admin", "school_librarian", "teacher");

  /** Anyone who works there. */
  public Staff any() {
    return with(ALL);
  }

  /** Who runs it day to day: branches and loan rules (LIB-07). */
  public Staff manager() {
    return with(MANAGERS);
  }

  /** Who decides who works there and what it pays. */
  public Staff owner() {
    return with(OWNERS);
  }

  private Staff with(Set<String> allowed) {
    if (tenantId == null || Collections.disjoint(roles, allowed)) {
      throw new Refused(Kind.FORBIDDEN, "FORBIDDEN", "Your role here does not allow this.");
    }
    return this;
  }
}

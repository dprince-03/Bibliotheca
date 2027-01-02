package org.bibliotheca.books.application;

import java.util.Collections;
import java.util.Set;
import java.util.UUID;
import org.bibliotheca.books.application.Refused.Kind;

/**
 * A person working for one organisation, as their token says: auth puts in it the roles they hold
 * there, and only after two-step sign-in.
 */
public record Staff(UUID accountId, UUID tenantId, Set<String> roles) {

  private static final Set<String> CATALOGUERS =
      Set.of("library_owner", "manager", "librarian", "school_admin", "school_librarian");
  private static final Set<String> ALL =
      Set.of(
          "library_owner", "manager", "librarian", "school_admin", "school_librarian", "teacher");

  /** Anyone who works there. */
  public Staff any() {
    return with(ALL);
  }

  /** Who keeps the catalogue (BOK-04). */
  public Staff cataloguer() {
    return with(CATALOGUERS);
  }

  private Staff with(Set<String> allowed) {
    if (tenantId == null || Collections.disjoint(roles, allowed)) {
      throw new Refused(Kind.FORBIDDEN, "FORBIDDEN", "Your role here does not allow this.");
    }
    return this;
  }
}

package org.bibliotheca.books.application;

import java.util.Set;

/** Who may do what here, by the roles in their token. */
public final class Roles {

  /** Who keeps the catalogue (BOK-04). */
  public static final Set<String> CATALOGUERS =
      Set.of("library_owner", "manager", "librarian", "school_admin", "school_librarian");

  /** Anyone who works there. */
  public static final Set<String> STAFF =
      Set.of(
          "library_owner", "manager", "librarian", "school_admin", "school_librarian", "teacher");

  private Roles() {}
}

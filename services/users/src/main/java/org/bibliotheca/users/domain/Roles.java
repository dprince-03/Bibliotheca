package org.bibliotheca.users.domain;

import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Which roles exist, and who may give them. */
public final class Roles {

  /**
   * Bibliotheca itself, as an organisation: its staff switch to it like anyone who works somewhere,
   * so they too need two-step sign-in (ACC-03).
   */
  public static final UUID PLATFORM = UUID.fromString("00000000-0000-7000-8000-000000000001");

  /** Decides who is platform staff. */
  public static final String STAFF_ADMIN = "staff.admin";

  private static final Set<String> PLATFORM_ROLES =
      Set.of(STAFF_ADMIN, "library.review", "audit.read");

  /** Whoever registered the organisation, by its type. */
  private static final Map<String, String> OWNERS =
      Map.of("library", "library_owner", "school", "school_admin");

  /** From an accepted invitation. */
  private static final Set<String> INVITED =
      Set.of("manager", "librarian", "school_librarian", "teacher");

  /** What the holder of each owner role may give to someone who already works there. */
  private static final Map<String, Set<String>> GIVEN_BY =
      Map.of(
          "library_owner",
          Set.of("manager", "librarian"),
          "school_admin",
          Set.of("school_librarian", "teacher"),
          STAFF_ADMIN,
          PLATFORM_ROLES);

  private Roles() {}

  /**
   * @throws IllegalArgumentException for a type with no owner role
   */
  public static String ownerOf(String tenantType) {
    String role = OWNERS.get(tenantType);
    if (role == null) {
      throw new IllegalArgumentException("not a kind of organisation");
    }
    return role;
  }

  public static boolean invited(String role) {
    return INVITED.contains(role);
  }

  /** Whether the role decides who works there; each organisation keeps at least one. */
  public static boolean owner(String role) {
    return GIVEN_BY.containsKey(role);
  }

  public static boolean mayGive(Set<String> held, String role) {
    return held.stream().anyMatch(h -> GIVEN_BY.getOrDefault(h, Set.of()).contains(role));
  }

  /** Whether a role belongs in this tenant at all: platform roles only in the platform's own. */
  public static boolean fits(UUID tenantId, String role) {
    return tenantId.equals(PLATFORM) == PLATFORM_ROLES.contains(role);
  }
}

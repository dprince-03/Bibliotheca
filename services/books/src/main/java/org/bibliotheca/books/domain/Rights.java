package org.bibliotheca.books.domain;

import java.util.Arrays;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import org.bibliotheca.platform.rules.InvalidValue;

/**
 * Where a book may be offered (BOK-03).
 *
 * @param territories country codes; empty means everywhere
 */
public record Rights(boolean publicDomain, List<String> territories) {

  private static final Set<String> COUNTRIES =
      Set.copyOf(Arrays.asList(java.util.Locale.getISOCountries()));

  public Rights {
    territories = territories == null ? List.of() : territories;
    if (!territories.stream().allMatch(c -> c != null && COUNTRIES.contains(c))) {
      throw new InvalidValue(
          "RIGHTS_INVALID", "territories takes ISO 3166 country codes, such as NG.");
    }
    territories = List.copyOf(new TreeSet<>(territories));
  }

  public static Rights everywhere() {
    return new Rights(false, List.of());
  }
}

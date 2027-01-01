package org.bibliotheca.library.domain;

import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.UUID;
import java.util.regex.Pattern;

/**
 * The registration form (LIB-01).
 *
 * @param documents the IDs, in files, of its government registration documents
 */
public record Registration(
    String name, String country, List<BranchDetails> branches, List<UUID> documents) {

  public static final int NAME_MAX = 120;
  public static final int MAX_BRANCHES = 100;
  public static final int MAX_DOCUMENTS = 10;

  private static final Pattern COUNTRY = Pattern.compile("[A-Z]{2}");

  public Registration {
    name = Texts.line(name, NAME_MAX, "NAME_INVALID", "The name");
    if (country == null || !COUNTRY.matcher(country).matches()) {
      throw new InvalidValue("COUNTRY_INVALID", "Use a two-letter country code such as NG.");
    }
    branches = branches == null ? List.of() : branches;
    if (branches.size() > MAX_BRANCHES || branches.stream().anyMatch(Objects::isNull)) {
      throw new InvalidValue("BRANCHES_INVALID", "Send up to " + MAX_BRANCHES + " branches.");
    }
    branches = List.copyOf(branches);
    documents = documents == null ? List.of() : documents;
    if (documents.size() > MAX_DOCUMENTS
        || documents.stream().anyMatch(Objects::isNull)
        || new HashSet<>(documents).size() != documents.size()) {
      throw new InvalidValue(
          "DOCUMENTS_INVALID", "Send up to " + MAX_DOCUMENTS + " different documents.");
    }
    documents = List.copyOf(documents);
  }

  /** Whether staff have what they need to decide. */
  public boolean complete() {
    return !branches.isEmpty()
        && branches.stream().allMatch(BranchDetails::complete)
        && !documents.isEmpty();
  }
}

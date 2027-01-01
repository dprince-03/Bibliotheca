package org.bibliotheca.files.application;

import java.util.Set;
import java.util.UUID;

/** The services that own files. Each decides who may download its own. */
public interface FileOwners {

  /** Who is asking, as their token says. */
  record Asker(UUID accountId, UUID tenantIdOrNull, Set<String> roles) {}

  /** The owning service gave no answer that can be used. */
  final class NoAnswer extends RuntimeException {
    public NoAnswer(String why) {
      super(why, null, false, false);
    }
  }

  /**
   * @throws NoAnswer if the service could not be asked; nobody gets the file then
   */
  boolean allows(String owner, UUID fileId, Asker asker);
}

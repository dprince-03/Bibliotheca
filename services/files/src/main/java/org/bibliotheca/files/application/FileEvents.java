package org.bibliotheca.files.application;

/** What owning services hear. Call inside the change's transaction. */
public interface FileEvents {

  void ready(StoredFile file);

  void blocked(StoredFile file, String reasonCode);
}

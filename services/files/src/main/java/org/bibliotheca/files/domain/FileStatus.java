package org.bibliotheca.files.domain;

import java.util.Locale;

public enum FileStatus {
  /** The person has a link to upload it, and has not said it is done. */
  WAITING,
  /** Safe from its uploader, and being scanned. */
  CHECKING,
  READY,
  BLOCKED,
  /** Nobody sees it any more; the sweep clears its storage and then the row. */
  REMOVED;

  public String code() {
    return name().toLowerCase(Locale.ROOT);
  }

  public static FileStatus parse(String code) {
    return valueOf(code.toUpperCase(Locale.ROOT));
  }
}

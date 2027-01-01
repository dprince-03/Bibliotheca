package org.bibliotheca.files.domain;

import java.util.Arrays;
import java.util.Set;
import java.util.stream.Collectors;

/** What a file is for. It decides who owns it, and which types and sizes are allowed. */
public enum Purpose {
  /** Proof that a library or school is real (LIB-01). */
  LIBRARY_DOCUMENT(
      "library_document",
      "library",
      Set.of("application/pdf", "image/jpeg", "image/png"),
      10L * 1024 * 1024);

  private final String code;
  private final String owner;
  private final Set<String> contentTypes;
  private final long maxBytes;

  Purpose(String code, String owner, Set<String> contentTypes, long maxBytes) {
    this.code = code;
    this.owner = owner;
    this.contentTypes = contentTypes;
    this.maxBytes = maxBytes;
  }

  public static Purpose parse(String code) {
    return Arrays.stream(values())
        .filter(p -> p.code.equals(code))
        .findFirst()
        .orElseThrow(() ->
            new InvalidValue(
                "PURPOSE_INVALID",
                "The purpose must be one of: "
                    + Arrays.stream(values()).map(Purpose::code).collect(Collectors.joining(", "))
                    + "."));
  }

  /** What the uploader says; the scan checks the file itself. */
  public void check(String contentType, long bytes) {
    if (contentType == null || !contentTypes.contains(contentType)) {
      throw new InvalidValue(
          "CONTENT_TYPE_NOT_ALLOWED",
          "The type must be one of: "
              + String.join(", ", contentTypes.stream().sorted().toList())
              + ".");
    }
    if (bytes < 1 || bytes > maxBytes) {
      throw new InvalidValue(
          "SIZE_NOT_ALLOWED", "The size must be from 1 to " + maxBytes + " bytes.");
    }
  }

  public String code() {
    return code;
  }

  /** The service that uses the file and decides who may download it. */
  public String owner() {
    return owner;
  }
}

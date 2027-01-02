package org.bibliotheca.platform.web;

import java.util.UUID;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bibliotheca.platform.problem.ProblemException;

/** The parts of a request that every service reads the same way (docs/API.md). */
public final class Web {

  public static final int MAX_LIMIT = 200;

  private static final Pattern ETAG = Pattern.compile("(?:W/)?\"(\\d{1,9})\"");

  private Web() {}

  /** How many items a page holds, up to {@link #MAX_LIMIT}. */
  public static int limit(int limit) {
    return limit(limit, MAX_LIMIT);
  }

  public static int limit(int limit, int max) {
    if (limit < 1 || limit > max) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid limit", "limit must be from 1 to " + max + ".");
    }
    return limit;
  }

  /** A cursor that is the last item's ID. */
  public static UUID idCursor(String cursor) {
    if (cursor == null) {
      return null;
    }
    try {
      return UUID.fromString(cursor);
    } catch (IllegalArgumentException e) {
      throw badCursor();
    }
  }

  public static ProblemException badCursor() {
    return new ProblemException(
        400, "VALIDATION_FAILED", "Invalid cursor", "Use next_cursor from the page before.");
  }

  public static String etag(int version) {
    return "\"" + version + "\"";
  }

  /** The version in If-Match, which every change to something people edit must send. */
  public static int ifMatch(String header) {
    if (header == null) {
      throw new ProblemException(
          428, "IF_MATCH_REQUIRED", "If-Match required", "Send the ETag you read in If-Match.");
    }
    Matcher m = ETAG.matcher(header.strip());
    return m.matches() ? Integer.parseInt(m.group(1)) : -1; // no version matches it: 412
  }

  /** The Idempotency-Key a request that moves a book or money must send. */
  public static UUID idempotencyKey(String header) {
    if (header == null) {
      throw new ProblemException(
          400,
          "IDEMPOTENCY_KEY_REQUIRED",
          "Idempotency-Key required",
          "Send a new UUID in Idempotency-Key for each thing you mean to do once.");
    }
    try {
      return UUID.fromString(header.strip());
    } catch (IllegalArgumentException e) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid Idempotency-Key", "Idempotency-Key must be a UUID.");
    }
  }
}

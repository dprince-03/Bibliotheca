package org.bibliotheca.library.api;

import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import org.bibliotheca.library.application.Staff;
import org.bibliotheca.platform.problem.ProblemException;
import org.bibliotheca.platform.security.TokenClaims;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.oauth2.jwt.Jwt;

/** The parts of docs/API.md that every controller shares. */
final class Http {

  static final String ROLES_CLAIM = "roles";

  /** Platform staff who decide applications (proposed role name). */
  static final String REVIEW_ROLE = "library.review";

  static final int MAX_LIMIT = 200;

  private static final Pattern ETAG = Pattern.compile("(?:W/)?\"(\\d{1,9})\"");

  private Http() {}

  /** One page: the store is asked for one more than fits, which tells whether there is a next. */
  record Page<T>(List<T> items, String nextCursor) {

    static <R, T> Page<T> of(
        List<R> rows, int limit, Function<R, T> body, Function<R, String> cursor) {
      boolean more = rows.size() > limit;
      List<R> shown = more ? rows.subList(0, limit) : rows;
      return new Page<>(
          shown.stream().map(body).toList(), more ? cursor.apply(shown.getLast()) : null);
    }
  }

  static int limit(int limit, int max) {
    if (limit < 1 || limit > max) {
      throw new ProblemException(
          400, "VALIDATION_FAILED", "Invalid limit", "limit must be from 1 to " + max + ".");
    }
    return limit;
  }

  /** A cursor that is the last item's ID. */
  static UUID idCursor(String cursor) {
    if (cursor == null) {
      return null;
    }
    try {
      return UUID.fromString(cursor);
    } catch (IllegalArgumentException e) {
      throw badCursor();
    }
  }

  static ProblemException badCursor() {
    return new ProblemException(
        400, "VALIDATION_FAILED", "Invalid cursor", "Use next_cursor from the page before.");
  }

  static String etag(int version) {
    return "\"" + version + "\"";
  }

  /** The version in If-Match, which every change to something people edit must send. */
  static int ifMatch(String header) {
    if (header == null) {
      throw new ProblemException(
          428, "IF_MATCH_REQUIRED", "If-Match required", "Send the ETag you read in If-Match.");
    }
    Matcher m = ETAG.matcher(header.strip());
    return m.matches() ? Integer.parseInt(m.group(1)) : -1; // no version matches it: 412
  }

  static boolean reviews(Jwt token) {
    List<String> roles = token.getClaimAsStringList(ROLES_CLAIM);
    return roles != null && roles.contains(REVIEW_ROLE);
  }

  static void requireReviewer(Jwt token) {
    if (!reviews(token)) {
      throw new AccessDeniedException("missing role");
    }
  }

  /** The caller and the organisation their token is switched to, if it is. */
  static Staff staff(Jwt token) {
    List<String> roles = token.getClaimAsStringList(ROLES_CLAIM);
    return new Staff(
        TokenClaims.accountId(token),
        TokenClaims.tenantId(token).orElse(null),
        roles == null ? Set.of() : Set.copyOf(roles));
  }

  static boolean emailVerified(Jwt token) {
    return Boolean.TRUE.equals(token.getClaimAsBoolean("email_verified"));
  }
}

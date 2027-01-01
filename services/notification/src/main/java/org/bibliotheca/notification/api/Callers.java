package org.bibliotheca.notification.api;

import org.bibliotheca.platform.problem.ProblemException;
import org.springframework.security.oauth2.jwt.Jwt;

/** Each internal path is for one service: a stolen secret must not open the others' too. */
final class Callers {

  private Callers() {}

  static void only(String service, Jwt token) {
    if (!service.equals(token.getSubject())) {
      throw new ProblemException(
          403, "FORBIDDEN", "Not allowed", "Another service makes this call.");
    }
  }
}

package org.bibliotheca.platform.security;

import jakarta.servlet.http.HttpServletRequest;
import org.bibliotheca.platform.problem.Problems;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** 401 and 403 as problem details. The token check sends its failures here. */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE - 1)
class SecurityProblemHandler {

  @ExceptionHandler(AuthenticationException.class)
  ResponseEntity<ProblemDetail> unauthenticated(HttpServletRequest request) {
    ProblemDetail problem =
        Problems.create(
            HttpStatus.UNAUTHORIZED,
            "UNAUTHENTICATED",
            "Not signed in",
            "The access token is missing, expired or not valid.");
    return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
        .header(HttpHeaders.WWW_AUTHENTICATE, "Bearer")
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  @ExceptionHandler(AccessDeniedException.class)
  ResponseEntity<ProblemDetail> forbidden(HttpServletRequest request) {
    ProblemDetail problem =
        Problems.create(
            HttpStatus.FORBIDDEN, "FORBIDDEN", "Not allowed", "You are not allowed to do this.");
    return ResponseEntity.status(HttpStatus.FORBIDDEN)
        .body(Problems.complete(problem, request.getRequestURI()));
  }
}

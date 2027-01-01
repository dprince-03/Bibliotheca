package org.bibliotheca.library.api;

import jakarta.servlet.http.HttpServletRequest;
import org.bibliotheca.library.application.Refused;
import org.bibliotheca.library.domain.InvalidValue;
import org.bibliotheca.platform.problem.Problems;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** library's own refusals as problem details. Everything else is the platform library's. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class RefusalsAdvice {

  @ExceptionHandler(InvalidValue.class)
  ResponseEntity<ProblemDetail> invalid(InvalidValue e, HttpServletRequest request) {
    return answer(HttpStatus.BAD_REQUEST, e.code(), "Not a valid value", e.getMessage(), request);
  }

  @ExceptionHandler(Refused.class)
  ResponseEntity<ProblemDetail> refused(Refused e, HttpServletRequest request) {
    HttpStatus status =
        switch (e.kind()) {
          case FORBIDDEN -> HttpStatus.FORBIDDEN;
          case NOT_FOUND -> HttpStatus.NOT_FOUND;
          case CONFLICT -> HttpStatus.CONFLICT;
          case STALE -> HttpStatus.PRECONDITION_FAILED;
          case RULE -> HttpStatus.UNPROCESSABLE_CONTENT;
          case TOO_MANY -> HttpStatus.TOO_MANY_REQUESTS;
          case UNAVAILABLE -> HttpStatus.SERVICE_UNAVAILABLE;
        };
    return answer(status, e.code(), status.getReasonPhrase(), e.getMessage(), request);
  }

  private static ResponseEntity<ProblemDetail> answer(
      HttpStatusCode status, String code, String title, String detail, HttpServletRequest request) {
    ProblemDetail problem = Problems.create(status, code, title, detail);
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }
}

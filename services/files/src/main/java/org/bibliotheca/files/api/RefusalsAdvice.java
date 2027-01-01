package org.bibliotheca.files.api;

import jakarta.servlet.http.HttpServletRequest;
import org.bibliotheca.files.application.Refused;
import org.bibliotheca.files.application.Storage;
import org.bibliotheca.files.domain.InvalidValue;
import org.bibliotheca.platform.problem.Problems;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/** files' own refusals as problem details. Everything else is the platform files'. */
@RestControllerAdvice
@Order(Ordered.HIGHEST_PRECEDENCE)
class RefusalsAdvice {

  private static final Logger log = LoggerFactory.getLogger(RefusalsAdvice.class);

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

  @ExceptionHandler(Storage.Unavailable.class)
  ResponseEntity<ProblemDetail> storage(Storage.Unavailable e, HttpServletRequest request) {
    // The class only: storage's own message can quote a link.
    log.error("Storage did not answer: {}", e.getCause().getClass().getName());
    return answer(
        HttpStatus.SERVICE_UNAVAILABLE,
        "STORAGE_UNAVAILABLE",
        "Try again later",
        "The file storage did not answer.",
        request);
  }

  private static ResponseEntity<ProblemDetail> answer(
      HttpStatusCode status, String code, String title, String detail, HttpServletRequest request) {
    ProblemDetail problem = Problems.create(status, code, title, detail);
    return ResponseEntity.status(status)
        .contentType(MediaType.APPLICATION_PROBLEM_JSON)
        .body(Problems.complete(problem, request.getRequestURI()));
  }
}

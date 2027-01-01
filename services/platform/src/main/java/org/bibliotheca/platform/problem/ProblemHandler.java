package org.bibliotheca.platform.problem;

import jakarta.servlet.http.HttpServletRequest;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import org.apache.tomcat.util.http.InvalidParameterException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

/**
 * Turns every error into RFC 9457 problem details, in one place (docs/CODING_STANDARDS.md). A
 * service's own advice runs first; this is the fallback.
 */
@RestControllerAdvice
@Order(Ordered.LOWEST_PRECEDENCE)
public class ProblemHandler extends ResponseEntityExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(ProblemHandler.class);

  @ExceptionHandler(ProblemException.class)
  ResponseEntity<ProblemDetail> handleProblem(ProblemException ex, HttpServletRequest request) {
    HttpStatusCode status = HttpStatusCode.valueOf(ex.status());
    ProblemDetail problem = Problems.create(status, ex.code(), ex.title(), ex.detail());
    return ResponseEntity.status(status).body(Problems.complete(problem, request.getRequestURI()));
  }

  /** A query string Tomcat cannot decode, such as broken UTF-8: the client's mistake, not ours. */
  @ExceptionHandler(InvalidParameterException.class)
  ResponseEntity<ProblemDetail> handleUnreadableParameters(HttpServletRequest request) {
    ProblemDetail problem =
        Problems.create(
            HttpStatus.BAD_REQUEST, "BAD_REQUEST", "Bad request", "The query could not be read.");
    return ResponseEntity.badRequest().body(Problems.complete(problem, request.getRequestURI()));
  }

  /**
   * Anything unexpected is a 500 with no internal detail. The log names the exception and where it
   * was thrown, but not its message, which can hold personal data (a database error quotes the
   * row's values).
   */
  @ExceptionHandler(Exception.class)
  ResponseEntity<ProblemDetail> handleUnexpected(Exception ex, HttpServletRequest request) {
    log.error("Unexpected {} at {}", causeChain(ex), firstFrame(ex));
    ProblemDetail problem =
        Problems.create(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "INTERNAL_ERROR",
            "Something went wrong",
            "The request failed. Try again later.");
    return ResponseEntity.internalServerError()
        .body(Problems.complete(problem, request.getRequestURI()));
  }

  /** Names the fields and the rule they broke, never the rejected values. */
  @Override
  protected ResponseEntity<Object> handleMethodArgumentNotValid(
      MethodArgumentNotValidException ex,
      HttpHeaders headers,
      HttpStatusCode status,
      WebRequest request) {
    ProblemDetail problem =
        Problems.create(
            status, "VALIDATION_FAILED", "Invalid request", "Some fields are missing or invalid.");
    List<Map<String, String>> errors =
        ex.getBindingResult().getFieldErrors().stream()
            .map(error ->
                Map.of(
                    "field",
                    error.getField(),
                    "code",
                    error.getCode() == null ? "Invalid" : error.getCode()))
            .toList();
    problem.setProperty("errors", errors);
    return createResponseEntity(problem, headers, status, request);
  }

  @Override
  protected ResponseEntity<Object> createResponseEntity(
      Object body, HttpHeaders headers, HttpStatusCode status, WebRequest request) {
    Object completed =
        body instanceof ProblemDetail problem
            ? Problems.complete(problem, Problems.pathOf(request))
            : body;
    return super.createResponseEntity(completed, headers, status, request);
  }

  private static String causeChain(Throwable ex) {
    StringBuilder chain = new StringBuilder(ex.getClass().getName());
    for (Throwable cause = ex.getCause(); cause != null && cause != ex; cause = cause.getCause()) {
      chain.append(" caused by ").append(cause.getClass().getName());
    }
    return chain.toString();
  }

  private static String firstFrame(Throwable ex) {
    return Arrays.stream(ex.getStackTrace()).findFirst().map(String::valueOf).orElse("unknown");
  }
}

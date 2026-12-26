package org.bibliotheca.platform.problem;

import jakarta.servlet.http.HttpServletRequest;
import java.net.URI;
import org.bibliotheca.platform.tracing.TraceIds;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.web.context.request.NativeWebRequest;
import org.springframework.web.context.request.WebRequest;

/**
 * Fills in the fields every problem carries: {@code code}, {@code instance} and {@code traceId}.
 */
public final class Problems {

  private Problems() {}

  public static ProblemDetail create(
      HttpStatusCode status, String code, String title, String detail) {
    ProblemDetail problem = ProblemDetail.forStatusAndDetail(status, detail);
    problem.setTitle(title);
    problem.setProperty("code", code);
    return problem;
  }

  /**
   * Adds what is missing. The instance is the path without the query, which may hold personal data.
   */
  public static ProblemDetail complete(ProblemDetail problem, String path) {
    if (problem.getProperties() == null || !problem.getProperties().containsKey("code")) {
      problem.setProperty("code", codeFor(problem.getStatus()));
    }
    if (problem.getInstance() == null && path != null) {
      problem.setInstance(URI.create(path));
    }
    TraceIds.currentTraceId().ifPresent(id -> problem.setProperty("traceId", id));
    return problem;
  }

  static String pathOf(WebRequest request) {
    if (request instanceof NativeWebRequest nativeRequest
        && nativeRequest.getNativeRequest() instanceof HttpServletRequest servlet) {
      return servlet.getRequestURI();
    }
    return null;
  }

  /** Codes for errors Spring raises itself; services set their own with ProblemException. */
  static String codeFor(int status) {
    return switch (status) {
      case 400 -> "BAD_REQUEST";
      case 401 -> "UNAUTHENTICATED";
      case 403 -> "FORBIDDEN";
      case 404 -> "NOT_FOUND";
      case 405 -> "METHOD_NOT_ALLOWED";
      case 406 -> "NOT_ACCEPTABLE";
      case 409 -> "CONFLICT";
      case 412 -> "PRECONDITION_FAILED";
      case 413 -> "PAYLOAD_TOO_LARGE";
      case 415 -> "UNSUPPORTED_MEDIA_TYPE";
      case 422 -> "UNPROCESSABLE";
      case 429 -> "RATE_LIMITED";
      case 503 -> "SERVICE_UNAVAILABLE";
      default -> status >= 500 ? "INTERNAL_ERROR" : "HTTP_" + status;
    };
  }
}

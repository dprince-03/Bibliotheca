package org.bibliotheca.platform.tracing;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import java.util.Optional;

/** The current trace, from the OpenTelemetry agent (ADR 0011). Empty when nothing is traced. */
public final class TraceIds {

  private TraceIds() {}

  public static Optional<String> currentTraceId() {
    SpanContext context = Span.current().getSpanContext();
    return context.isValid() ? Optional.of(context.getTraceId()) : Optional.empty();
  }

  /** The current span as a W3C {@code traceparent}, for event envelopes. */
  public static Optional<String> currentTraceparent() {
    SpanContext context = Span.current().getSpanContext();
    if (!context.isValid()) {
      return Optional.empty();
    }
    String flags = context.isSampled() ? "01" : "00";
    return Optional.of("00-" + context.getTraceId() + "-" + context.getSpanId() + "-" + flags);
  }
}

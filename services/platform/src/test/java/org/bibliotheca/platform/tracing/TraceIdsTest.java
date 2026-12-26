package org.bibliotheca.platform.tracing;

import static org.assertj.core.api.Assertions.assertThat;

import io.opentelemetry.api.trace.Span;
import io.opentelemetry.api.trace.SpanContext;
import io.opentelemetry.api.trace.TraceFlags;
import io.opentelemetry.api.trace.TraceState;
import io.opentelemetry.context.Context;
import io.opentelemetry.context.Scope;
import org.junit.jupiter.api.Test;

class TraceIdsTest {

  @Test
  void emptyWhenNothingIsTraced() {
    assertThat(TraceIds.currentTraceId()).isEmpty();
    assertThat(TraceIds.currentTraceparent()).isEmpty();
  }

  @Test
  void readsTheCurrentSpan() {
    SpanContext span =
        SpanContext.create(
            "4bf92f3577b34da6a3ce929d0e0e4736",
            "00f067aa0ba902b7",
            TraceFlags.getSampled(),
            TraceState.getDefault());
    try (Scope ignored = Context.current().with(Span.wrap(span)).makeCurrent()) {
      assertThat(TraceIds.currentTraceId()).contains("4bf92f3577b34da6a3ce929d0e0e4736");
      assertThat(TraceIds.currentTraceparent())
          .contains("00-4bf92f3577b34da6a3ce929d0e0e4736-00f067aa0ba902b7-01");
    }
  }
}

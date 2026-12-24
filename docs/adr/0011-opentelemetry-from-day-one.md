# 0011. OpenTelemetry from the first version

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

With dozens of services, a single request crosses many systems. Without tracing from the start, failures are hard to find.

## Decision

Every service sends traces, metrics and logs through the OpenTelemetry Collector from its first version. Traces go to Grafana Tempo, metrics to Prometheus, errors to Sentry. W3C trace context crosses HTTP, Kafka and RabbitMQ, including through outboxes.

## Consequences

- No personal data may go into spans, attributes or baggage.
- Sampling must be tuned for production cost (open question).

## Alternatives considered

- Vendor-specific agents: lock-in.

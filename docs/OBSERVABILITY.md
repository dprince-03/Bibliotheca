# Observability

How we see what the system is doing. Decided: OpenTelemetry in every service from its first version, the OpenTelemetry Collector, traces in Grafana Tempo, metrics in Prometheus, errors in Sentry, W3C `traceparent` across HTTP, Kafka and RabbitMQ.

## Rules (decided)

- Java services start with the OpenTelemetry Java agent; Python and Rust use the OpenTelemetry SDKs; web and mobile clients send traces for key journeys.
- Traces start at the gateway, which ignores `traceparent` from public clients.
- Each outbox row stores `traceparent`, and the relay restores it, so a published event continues its trace.
- Every log line carries the trace ID.
- No personal data in spans, span attributes, baggage, logs or metric labels.
- Sentry handles errors only, tagged with the trace ID.
- Local environments sample every trace; production samples fewer (rate open).
- The collector is a safety net for personal data in spans: it deletes the caller's address (`client.address`, Envoy's `peer.address`), the user agent, `url.query`, and the query string of `http.url` and `url.full` (proposed 2026-12-28). The OpenTelemetry Java agent and Envoy record these by default; the local smoke test fails if one gets through.
- Locally, traces go to Tempo and are viewed in Grafana at http://localhost:3300 (decided 2026-12-28; `deploy/local/README.md`).

## Signals

| Signal | Tool | Kept |
| --- | --- | --- |
| Traces | Tempo | 7 days |
| Metrics | Prometheus (long-term store later) | 30 days at full resolution |
| Logs | Loki (proposed) | 30 days |
| Errors | Sentry | 90 days |
| Audit | `audit` service (not observability) | 7 years |

## Logs

- Structured JSON: `timestamp`, `level`, `service`, `trace_id`, `span_id`, `tenant_id` (an ID is fine), `event`, `message`.
- Levels: `error` (someone must act), `warn` (unexpected, handled), `info` (business events), `debug` (off in production).

## Metrics every service exposes

- Request rate, error rate and duration by route (RED).
- Queue depth, consumer lag and dead-letter counts for workers.
- Database pool usage and slow queries.
- Business counters: loans started, returns, checkouts, payments failed, imports failed.

## Service level objectives (proposed)

| Journey | Objective (30 days) |
| --- | --- |
| Sign-in succeeds | 99.9% of attempts without server error |
| Desk lend or return | 99.9% succeed; 95% under 1 second |
| Open a book | 99.9% succeed; 95% under 3 seconds |
| Checkout completes after payment | 99.95% |
| Search | 99.5% succeed; 95% under 500 ms |

Alerts fire on error-budget burn rate (fast burn pages someone; slow burn opens a ticket), not on single spikes.

## Dashboards

- One overview per service (traffic, errors, latency, saturation).
- Journey dashboards for the objectives above.
- Business dashboard for the owner: sign-ups, active members, loans, sales, payouts, failed payments.
- Queue dashboard: depth, age of oldest job, dead letters.

## Open questions

- Production trace sampling rate (proposed: 10% plus 100% of errors and slow traces with tail sampling in the Collector)
- Log storage (Loki proposed)
- Remaining monitoring and on-call tools

# 0005. Kafka for events, RabbitMQ for jobs

- Status: Accepted (both chosen by the owner; the split rule is proposed)
- Date: 2026-12-14

## Context

Services need to share facts ("a book was returned") with many listeners, and to hand out work ("scan this file") to one worker with retries.

## Decision

- Kafka carries events: durable, ordered per key, replayable, many consumer groups.
- RabbitMQ carries jobs: one worker per job, retries with delays, dead-letter queues.
- Both are versioned and defined in Protobuf.

## Consequences

- Two brokers to run and monitor.
- Clear rule for developers: "did something happen?" → Kafka; "do this work" → RabbitMQ.

## Alternatives considered

- Kafka only: workable, but retries and dead letters are clumsier.
- RabbitMQ only: no replay for analytics and new listeners.

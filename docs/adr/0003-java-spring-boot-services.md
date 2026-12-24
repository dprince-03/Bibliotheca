# 0003. Java and Spring Boot as the default for services

- Status: Accepted (owner's decision, 2026-12-10)
- Date: 2026-12-14

## Context

Most services are business logic over PostgreSQL with REST, Kafka and RabbitMQ. A service may use another language if its workload needs it (decided 2026-12-11).

## Decision

Java (21 or later) and Spring Boot are the default. Rust is used for heavy workers (media, search, files, imports, similar-text). Python is used for recommendations, translations and server read-aloud.

## Consequences

- Mature libraries for every integration we need; the OpenTelemetry Java agent gives tracing with little code.
- Virtual threads help services with many open connections (`chat`).
- Three backend languages to hire for and maintain.

## Alternatives considered

- Go for services (the owner's earlier plan and skill set): lighter runtime, but the owner chose Java.

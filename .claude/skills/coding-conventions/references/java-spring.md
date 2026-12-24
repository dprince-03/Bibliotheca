# Java and Spring Boot (services)

Source of truth: `docs/CODING_STANDARDS.md` (Java) and `docs/PROJECT_STRUCTURE.md` (inside a Java service).

## Layout

```
services/borrow/
├── README.md              what it owns, how to run it, its events
├── PERSONAL_DATA.md       personal fields and how erasure works
├── Makefile               dev, test, lint, build
├── Dockerfile
├── .env.example
├── build.gradle.kts       or pom.xml
├── src/main/java/org/bibliotheca/borrow/
│   ├── api/               REST controllers, request and response mapping
│   ├── application/       use cases: lend, return, renew, grant access
│   ├── domain/            entities and rules; plain Java, no Spring annotations
│   ├── infrastructure/    database, outbox relay, Kafka, RabbitMQ, HTTP clients
│   └── config/
├── src/main/resources/db/migration/   Flyway migrations
└── src/test/java/…        unit, integration (Testcontainers), contract tests
```

## Style

- Java 21 or later; virtual threads where they help (for example `chat`).
- A supported Spring Boot line. Spring Web for REST. Spring Data JDBC or JPA, chosen once per service and used consistently.
- Records for values, requests and responses. Constructor injection with final fields; no field `@Autowired`.
- `Optional` for return values that may be empty; never for fields or parameters.
- Bean Validation on request records. Reject unknown fields.
- Never expose entities from controllers; map to response records.
- JSON field names `snake_case` (configure the object mapper once).

## Errors

- Domain exceptions (`LoanLimitReached`, `CopyAlreadyOnLoan`) carry a stable code.
- One `@RestControllerAdvice` maps them to RFC 9457 `ProblemDetail` with `code` and `traceId`. Business refusals are 422, state or version conflicts 409, not-yours 404.

## Transactions and messaging

- `@Transactional` on application services, never controllers. Read-only where it applies.
- The domain change and its `outbox` row are written in the same transaction. A relay publishes to Kafka and keeps the `traceparent`.
- Consumers insert into `processed_events` in the same transaction as their change.
- Set the tenant for row-level security per transaction: `set local app.tenant_id = ?` from the verified token.

## Calls to other services

- Generated clients from `contracts/openapi/`. Timeout 2 seconds by default; retries only on idempotent calls, with backoff and jitter; a circuit breaker around every downstream call.
- Service-to-service auth: mutual TLS plus a service token with its own audience.

## Security

- Spring Security resource server: validate the JWT (signature, audience, expiry) in every service, not only the gateway.
- Check role and ownership in the application layer. Actuator limited to `/healthz`, `/readyz` and metrics.
- `auth` uses Spring Authorization Server (proposed); passwords with Argon2id.

## Observability

- OpenTelemetry Java agent. Structured JSON logs with `trace_id`; IDs only, no personal data.

## Tooling

- Spotless (google-java-format), Error Prone, Checkstyle. Dependency and static security scans in CI.

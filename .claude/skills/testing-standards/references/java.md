# Java testing (services)

- JUnit 5 and AssertJ. Mockito only for third-party adapters, never for the database.
- Domain rules as plain unit tests (no Spring context): fees, due dates, renewals, licence checks, graduation. `@ParameterizedTest` for boundaries and the fee test vectors.
- Integration tests with Testcontainers: PostgreSQL (with row-level security policies applied by Flyway), MongoDB, Kafka, RabbitMQ.
- Test as the application user, not a superuser, so row-level security is really applied.
- Controller tests with `@WebMvcTest` or full HTTP tests; check problem-details bodies and stable `code` values.
- Contract tests: responses validate against `contracts/openapi/<service>/v1.yaml`; consumer-driven contract tests for callers.
- Messaging: the outbox row is written in the same transaction; a consumer given the same event twice changes nothing.
- Concurrency: two desks lending the same copy at once, one succeeds and one gets 409 (the partial unique index).
- Inject a `Clock` so due dates, holds and the 30-day deletion wait are testable.
- Security tests with a JWT for each role and tenant; another tenant's ID returns 404.

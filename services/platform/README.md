# platform

The shared Java library for Bibliotheca's services (ADR 0020). It holds plumbing only: no business rules, no domain types and no contract messages. It is a library, not a service: it has no database, deployment or gateway route of its own.

Version **0.1.0**. Services pin the version they use.

## What it gives a service

Each part switches on only when the service has the matching Spring Boot starter.

| Part | Needs | What it does |
| --- | --- | --- |
| `ids.Ids` | nothing | UUIDv7 IDs (docs/DATA_MODEL.md) |
| `caller.CallerContext` | nothing | Who the work is for: an account and its tenant, or the service itself for one tenant |
| `problem` | `starter-webmvc` | Every error as RFC 9457 problem details with a `code`, the path as `instance`, and `traceId`. `ProblemException` for errors the caller can act on. Unexpected errors are a 500 that reveals nothing, and the log names the exception but not its message |
| `security` | `starter-security-oauth2-resource-server` | Deny by default. Checks signature, expiry, audience, and that `sub` and `tenant_id` are UUIDs. Sets the caller from the token, never from the gateway's headers. 401 and 403 as problem details. `/v1/internal/**` takes only service tokens, and is closed unless `service-audience` is set. `auth` checks them with its keys in memory, through a `ServiceTokenDecoder` bean |
| `calls.ServiceCalls` | `starter-webmvc`, and `service-calls.auth-url` set | Calls another service's `/v1/internal/**` with a service token from `auth` (ADR 0024), and keeps the token for half its life. Every way it can fail is one exception, `NoAnswer` |
| `tenancy` | `starter-jdbc`, `starter-flyway` | Every transaction sets `app.tenant_id` and `app.account_id` for row-level security. The settings end with the transaction |
| `tenancy.Scope` | `starter-jdbc` | Opens what a service's own policies allow beyond the caller's tenant, such as public pages, for one transaction |
| `rules` | `starter-webmvc` | `Refused` and `InvalidValue`, answered as problem details; `Texts` for what people type; `Codes` for enums in the API and the database |
| `security.Person` | the above and the resource server | Who asks, and the roles they hold in the organisation they switched to |
| `web` | `starter-webmvc` | Pages and cursors, `If-Match` and ETags, `Idempotency-Key` |
| `idempotency.Idempotency` | `starter-jdbc`, `starter-flyway` | Does a request once per `Idempotency-Key`, and answers a repeat with what the first made |
| `outbox.Outbox` | `starter-jdbc`, `starter-flyway` | Writes an event in the same transaction as the change |
| `outbox.OutboxRelay` | the above and `starter-kafka` | Sends committed events to Kafka in order, one replica at a time |
| `events.ProcessedEvents` | `starter-jdbc`, `starter-flyway` | Runs a handler once per event and consumer, as the event's tenant |
| `events.EventHandling` | the above, `starter-kafka` and `starter-actuator` | What a listener does: skips and counts what it cannot read, handles the rest once. Failures are retried until they succeed, 1 second to 1 minute apart |
| `events.EventEnvelopes`, `EventEnvelope` | nothing | Makes the envelope for a new message; reads the envelope of any message |

## Using it in a service

```kotlin
repositories {
  mavenCentral()
  maven {
    url = uri("https://maven.pkg.github.com/<owner>/<repo>")
    credentials {
      username = System.getenv("GITHUB_ACTOR")
      password = System.getenv("GITHUB_TOKEN")
    }
  }
}

dependencies { implementation("org.bibliotheca:platform:0.1.0") }
```

On one machine, `make publish-local` here and `mavenLocal()` in the service work without GitHub.

```yaml
spring:
  application:
    name: borrow # the producer in every envelope
bibliotheca:
  security:
    jwk-set-uri: ${TOKEN_JWKS_URI}
    audience: ${TOKEN_AUDIENCE}
    issuer: ${TOKEN_ISSUER:} # checked only when set
    public-paths: ["/v1/books/**"] # optional
    service-audience: borrow # optional: opens /v1/internal/** to service tokens for this service
    service-callers: [membership] # the services that may call it
  service-calls: # optional: for calling other services
    auth-url: ${AUTH_URL}
    secret: ${SERVICE_SECRET:} # this service's own
  outbox:
    enabled: true # false in a service that publishes nothing
```

The service starts only if `jwk-set-uri` and `audience` are set.

### Row-level security

Every tenant-owned table uses the pattern in `docs/DATA_MODEL.md`:

```sql
alter table loans enable row level security;
alter table loans force row level security; -- the service's role owns the table
create policy loans_tenant on loans
  using (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid)
  with check (tenant_id = nullif(current_setting('app.tenant_id', true), '')::uuid);
```

The settings exist only inside a transaction, so reads and writes of tenant-owned tables must run in one (`@Transactional` or `TransactionTemplate`). Outside a transaction, row-level security shows no rows. The service must connect as an ordinary role, not a superuser, because superusers skip row-level security.

### Publishing an event

```java
NewEnvelope e = envelopes.next(tenantId);
LoanStarted event =
    LoanStarted.newBuilder()
        .setEnvelope(
            Envelope.newBuilder()
                .setEventId(e.eventId())
                .setOccurredAt(e.occurredAt())
                .setProducer(e.producer())
                .setTraceparent(e.traceparent()))
        // ... the event's own fields, IDs only
        .build();
outbox.add("borrow.loan.started.v1", loanId.toString(), event.toByteArray()); // inside the transaction
```

Set `tenant_id` on the envelope from `e.tenantId()` when it is present. The outbox refuses a message with no envelope, a topic that is not `service.thing.happened.v1`, and any call outside a transaction.

### Handling an event

```java
@KafkaListener(topics = "auth.account.registered.v1")
void on(ConsumerRecord<String, byte[]> message) {
  events.handle(
      "users.on-account-registered",
      message,
      bytes -> UUID.fromString(AccountRegistered.parseFrom(bytes).getAccountId()),
      this::createPerson);
}
```

Configure the consumer with `ByteArrayDeserializer` for values. The handler runs in a transaction as the event's tenant; if it throws, nothing is recorded and Kafka delivers the event again.

## Its tables

The library keeps its own tables, migrated from `db/platform` with their own history table (`platform_schema_history`) after the service's migrations:

- `platform_outbox`: events waiting to be sent, kept 7 days after sending.
- `platform_idempotency_keys`: what each `Idempotency-Key` made, kept 24 hours. The request is kept only as a hash.
- `platform_processed_events`: event IDs each consumer has handled, kept 35 days, longer than Kafka keeps any event.

## The test kit

`testImplementation(testFixtures("org.bibliotheca:platform:0.1.0"))` gives `org.bibliotheca.platform.testing`:

- `ServiceTest`: the running service with real PostgreSQL and Kafka, as an ordinary database role. `RunningService` is the same without PostgreSQL.
- `OtherServices`: `auth`'s key set and service tokens, and whatever a test says the other services answer.
- `Person`, `Topics` and `TestClock`: who asks, sending and seeing events, and moving time.

## Releasing a version

1. Change `version` in `build.gradle.kts` and note the change here.
2. Merge, then tag the commit `platform-v<version>`, such as `platform-v0.1.0`. The `library platform` workflow publishes it to GitHub Packages.
3. Services move to it on their own branches.

## Run it

- `make test`: unit tests, and integration tests with real PostgreSQL and Kafka through Testcontainers. Needs Docker.
- `make lint`: formatting check.

## Not done yet

- `auth`, `users`, `library`, `files`, `notification`, `email` and `audit` still have their own copies of some of this. They move over when they are next changed.
- An outbox for Mongo services (`reading`), and outboxes for RabbitMQ jobs.
- Roles and permissions from the token: the claims are not defined yet (`auth`, slice 1).
- A metric for the age of the oldest unsent event, for an alert.

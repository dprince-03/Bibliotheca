# Coding standards

Shared rules first, then per language. Formatters and linters enforce what they can; reviewers check the rest.

## Everyone

- Names say what things are: `activeLoanCount`, not `cnt`. No `utils`, `helpers` or `common` dumping grounds.
- Functions do one thing. Guard clauses instead of deep nesting.
- Errors are handled where something can be done about them; otherwise they propagate with context.
- No personal data in logs. Log IDs.
- Money uses the shared money library; never floats.
- Time is UTC in storage and APIs; convert only for display.
- No commented-out code. Comments explain *why*, not *what*.
- Every public function, endpoint and event is documented.

## Java (services)

| Topic | Rule |
| --- | --- |
| Version | Java 21 or later (virtual threads where useful) |
| Framework | Spring Boot; Spring Web for REST; Spring Data JDBC or JPA per service, consistently |
| Build | Gradle with the Kotlin DSL (`build.gradle.kts`), with the Gradle wrapper committed (decided 2026-12-24) |
| Layout | `api`, `application`, `domain`, `infrastructure`, `config` (see PROJECT_STRUCTURE.md) |
| Domain | Plain Java; no Spring annotations in `domain` |
| Immutability | Records for values and DTOs |
| Nulls | `Optional` for return values that may be empty; never for fields or parameters |
| Errors | Domain exceptions mapped to RFC 9457 problem details in one place |
| Format and lint | Spotless (google-java-format), Error Prone, Checkstyle |
| Tests | JUnit 5, AssertJ, Testcontainers |

## JavaScript (web, marketing, admin)

| Topic | Rule |
| --- | --- |
| Language | JavaScript only, ES modules; **no TypeScript files** (decided) |
| Types | JSDoc on exported functions and components to document shapes |
| Framework | Next.js App Router; React function components and hooks |
| Data | TanStack Query for server state; no global store unless needed |
| Styling | Design tokens through CSS custom properties; no raw colours or sizes |
| Format and lint | Prettier, ESLint (including jsx-a11y and React hooks rules) |
| Tests | Vitest and Testing Library; Playwright for end-to-end |

## Kotlin (mobile)

| Topic | Rule |
| --- | --- |
| UI | Compose Multiplatform; stateless composables with state hoisted to view models |
| Architecture | Unidirectional data flow: UI → view model → use case → repository |
| Concurrency | Coroutines and Flow; no blocking calls on the main thread |
| Format and lint | ktlint, detekt |
| Tests | kotlin.test, Turbine for flows, Compose UI tests |

## Rust (workers, search, desktop)

| Topic | Rule |
| --- | --- |
| Edition | Latest stable edition |
| Errors | `thiserror` for libraries, `anyhow` at binaries' edges |
| Async | Tokio |
| Safety | No `unsafe` without a comment and a reviewer from the owning team |
| Format and lint | rustfmt, clippy with warnings as errors |
| Tests | Unit tests beside code; integration tests in `tests/` |

## Python (recommendations, translations)

| Topic | Rule |
| --- | --- |
| Version | Latest supported Python 3 |
| Typing | Type hints everywhere; checked with a type checker in CI |
| Format and lint | Ruff (format and lint) |
| Packaging | One `pyproject.toml` per service, locked dependencies |
| Tests | pytest |

## Go (scripts)

| Topic | Rule |
| --- | --- |
| Use | Developer and operations scripts in `scripts/` only |
| Format and lint | gofmt, go vet, golangci-lint |
| Errors | Wrap with `%w`; no panics in normal flow |

## Contracts

- OpenAPI 3.1 for REST; field names `snake_case`.
- Protobuf for events and jobs; `buf lint` and `buf breaking` must pass.
- Changing a contract is its own pull request, merged before the code that uses it.

# Kotlin and Compose Multiplatform (mobile)

Source of truth: `docs/CLIENTS.md` (mobile) and `docs/CODING_STANDARDS.md` (Kotlin). See also the `mobile-development` skill.

## Layout

```
clients/mobile/
  androidApp/          Android entry point
  iosApp/              iOS entry point
  shared/              Compose UI, view models, use cases, repositories
    src/commonMain/kotlin/org/bibliotheca/
      features/reader/  author/  library/  school/
      designsystem/    generated tokens and components
      data/            api client, local database, offline sync
    src/androidMain/   platform code: Readium Kotlin, LCP, camera, FCM
    src/iosMain/       platform code: Readium Swift, LCP, camera, APNs
```

## Style

- Unidirectional data flow: UI → view model → use case → repository.
- Stateless composables; state hoisted to view models and exposed as `StateFlow`.
- Coroutines and Flow; no blocking calls on the main thread.
- Platform features behind one `expect`/`actual` or interface in `commonMain`: the reader, copy protection, barcode scanning, push.
- Networking with a Ktor client generated from `contracts/openapi/`. Local database: SQLDelight or Room multiplatform (not decided).
- Tokens from the design system as Kotlin objects; no raw colours or sizes.
- Strings from resources; layouts allow 40% longer text. Respect system font scale.
- Every interactive element has a content description; touch targets at least 44 dp.

## Tooling

- ktlint and detekt. Tests with kotlin.test, Turbine for flows, Compose UI tests.

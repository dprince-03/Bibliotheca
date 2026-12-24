# Kotlin testing (mobile)

- `kotlin.test` in `commonTest` for view models, use cases and repositories.
- Turbine for Flow emissions; inject a test dispatcher and a clock.
- Compose UI tests for each screen state, including accessibility semantics (content descriptions, touch target size).
- Fake the API client from the OpenAPI shapes; test offline behaviour: downloaded books and notes work offline, progress is queued and synced, the licence check after 30 days.
- Platform code behind interfaces (reader, LCP, scanner, push) gets fakes in common tests and small platform tests in `androidTest` and iOS tests.
- Release builds are tested on a low-memory Android device (2 GB RAM) before release.

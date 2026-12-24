# Client testing: web, marketing, admin, end to end

## Component tests

- Vitest and Testing Library, in JavaScript. Query by role and label (`getByRole('button', { name: /renew loan/i })`), not test IDs or classes.
- `user-event` for interactions. Mock the network with MSW, using fixtures shaped by the OpenAPI specs.
- Test every state of a screen: loading, empty, error, offline and success.
- The desk: scans work by keyboard alone, the scan field keeps focus, results are announced.
- Prices are shown exactly as the API returns them; no client-side fee maths.

## Next.js

- `clients/web` is client-rendered: test hooks and screens, not server code.
- `clients/marketing` and `clients/admin`: test server-rendered pages for structured data (marketing) and role checks (admin).

## End to end

- Playwright for web; Maestro or platform UI tests for mobile. Run in staging on merge to `main`.
- Cover the main journeys only: sign up and two-step sign-in, join a library, reserve and lend at the desk, open a digital book, checkout with the provider's sandbox, publish a book, assign reading in a school.
- Seed through APIs or the seed scripts in `scripts/`, not by clicking through the UI.

## Accessibility (WCAG 2.2 AA)

- `@axe-core/playwright` on key pages and axe in component tests; fail CI on violations.
- Check 200% text size and 320 px width; manual VoiceOver, TalkBack and NVDA passes before each release.

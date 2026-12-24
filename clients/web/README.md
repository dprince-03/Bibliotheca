# web

The Bibliotheca app on the web, for every account type: reader, author, library and school. Client-rendered behind sign-in and built to static files, so the desktop app can bundle it.

A runnable shell: it builds, renders a placeholder, and has one passing test. JavaScript only, no TypeScript (ADR 0004). Rules: [docs/CLIENTS.md](../../docs/CLIENTS.md), [docs/DESIGN_SYSTEM.md](../../docs/DESIGN_SYSTEM.md).

## Run it

- `make dev`: install and run on http://localhost:3000
- `make test`: Vitest and Testing Library
- `make lint`: ESLint (with jsx-a11y) and Prettier
- `make build`: static export to `out/`

## Layout

```
src/
  app/            routes, thin: one route group per account type
  features/       reader/ author/ library/ school/ shared/
  lib/            api client, auth, i18n, offline, telemetry
```

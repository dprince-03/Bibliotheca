# marketing

The public marketing website: server-rendered for search engines and answer engines (docs/SEO_AEO.md).

A runnable shell: it builds, renders a placeholder, and has one passing test. JavaScript only, no TypeScript (ADR 0004). Rules: [docs/CLIENTS.md](../../docs/CLIENTS.md), [docs/DESIGN_SYSTEM.md](../../docs/DESIGN_SYSTEM.md).

## Run it

- `make dev`: install and run on http://localhost:3001
- `make test`: Vitest and Testing Library
- `make lint`: ESLint (with jsx-a11y) and Prettier
- `make build`: production build

## Layout

`src/app/` holds the public pages. Book, author and library pages, sitemaps and structured data come next (docs/SEO_AEO.md).

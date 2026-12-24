# admin

The internal staff admin: a separate app on its own domain, behind the admin gateway (ADR 0017). Every action is recorded by the services in `audit`.

A runnable shell: it builds, renders a placeholder, and has one passing test. JavaScript only, no TypeScript (ADR 0004). Rules: [docs/CLIENTS.md](../../docs/CLIENTS.md), [docs/DESIGN_SYSTEM.md](../../docs/DESIGN_SYSTEM.md).

## Run it

- `make dev`: install and run on http://localhost:3002
- `make test`: Vitest and Testing Library
- `make lint`: ESLint (with jsx-a11y) and Prettier
- `make build`: production build

## Layout

`src/app/` holds the staff screens: queues, finance and system (docs/REQUIREMENTS_FUNCTIONAL.md, section 16).

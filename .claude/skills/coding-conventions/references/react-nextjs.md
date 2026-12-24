# JavaScript and Next.js (web, marketing, admin)

Source of truth: `docs/CLIENTS.md`, `docs/CODING_STANDARDS.md` (JavaScript) and `docs/DESIGN_SYSTEM.md`.

## Hard rules

- JavaScript only, ES modules. No `.ts` or `.tsx` files, no `tsconfig.json` (decided). A third-party library may be written in TypeScript; our code is not.
- JSDoc on exported functions and components to document shapes:

```js
/**
 * @param {{ loan: { id: string, due_at: string }, onRenew: (id: string) => void }} props
 */
export function LoanRow({ loan, onRenew }) { … }
```

- Prices come from the API with the service fee already included. Clients never calculate fees.
- No text in code: every string comes from the translation files.
- No personal data in client logs, telemetry or crash reports.

## The three Next.js apps are different

| App | Rendering | Data |
| --- | --- | --- |
| `clients/web` | Client-rendered behind sign-in (proposed), so it builds to static files the Tauri desktop app bundles | Gateway through the generated API client; no Server Actions, no server-only data layer |
| `clients/marketing` | Server-rendered and static pages for search engines | Public, cached read-only endpoints, plus checkout pages for the mobile hand-off |
| `clients/admin` | Server-rendered behind sign-in, internal domain | Admin gateway; every action is recorded by the services in `audit` |

Because `clients/web` must build as static files, avoid features that need a Node server at runtime there (Server Actions, route handlers, request-time `cookies()`), and check `next build` with static export.

## Web app layout

```
clients/web/src/
  app/                 routes (App Router), thin: one route group per account type
  features/
    reader/  author/  library/  school/  shared/
  design-system/       generated tokens and components
  lib/                 api client, auth, i18n, offline, telemetry
```

- Each account type is a feature module, loaded only when used (code splitting).
- Feature code stays in its module; `clients/shared/` holds only what every JavaScript client needs.
- Generated code (API client, tokens) lives in `generated/` folders and is never edited by hand.

## Components and state

- React function components and hooks. Server Components only in `marketing` and `admin`.
- TanStack Query for server state, through the generated API client. No global store unless needed.
- URL search parameters for filters and pagination (cursor).
- Forms: controlled forms with schema validation shared with the API spec (library not decided).

## Styling

- Design tokens through CSS custom properties from the design system (`var(--library)`, `var(--space-4)`). No raw colours or pixel sizes; lint flags them.
- No Tailwind or component kit unless the owner decides one. Accessible headless primitives (library not decided).
- See `frontend-design-system` for tokens and components.

## Offline (web app)

- Service worker; IndexedDB for downloaded books, notes and the progress queue.
- Every screen has loading, empty, error and offline states.

## Reader

- Readium web toolkit. No printing. Protected school material carries a light name watermark (proposed).

## Desk

- Built for keyboard-wedge USB scanners: one focused scan input, scans end with Enter, nothing steals focus.

## Tooling

- Prettier, ESLint with `jsx-a11y` and React hooks rules. Vitest and Testing Library; Playwright for end to end.
- Env vars: only `NEXT_PUBLIC_*` reach the browser; never secrets.

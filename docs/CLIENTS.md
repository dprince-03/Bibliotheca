# Clients

The five apps and how each is built. Decided: one Bibliotheca app per platform for all four account types; a separate marketing website; a separate internal staff admin; JavaScript only (no TypeScript); Kotlin on mobile; Rust and Tauri on desktop.

## Overview

| App | Folder | Stack | Rendering |
| --- | --- | --- | --- |
| Marketing website | `clients/marketing` | Next.js, JavaScript | Server-rendered and static pages, for search engines |
| Bibliotheca web app | `clients/web` | Next.js, JavaScript | Client-rendered behind sign-in (proposed), so it can be bundled into the desktop app |
| Bibliotheca desktop app | `clients/desktop` | Rust, Tauri 2 | Bundles the web app's static build |
| Bibliotheca mobile app | `clients/mobile` | Kotlin, Compose Multiplatform (Android, iOS) | Native |
| Staff admin | `clients/admin` | Next.js, JavaScript | Server-rendered behind sign-in, internal domain |

Compose Multiplatform for iOS has been stable since version 1.8.0 (May 2025), so one Kotlin UI codebase can serve Android and iOS.

## Account types inside one app (decided)

- After sign-in, the person lands in their last-used account type; the **account switcher** lists every role they hold.
- Each account type is a **feature module** with its own navigation, home and screens: `reader`, `author`, `library`, `school` (with sub-areas for admin, school library, teacher, student, parent).
- Modules share the design system, API client, auth, offline storage and the reader engine.
- A module loads only when used (code splitting on web; lazy navigation graphs on mobile), so readers don't download the library desk.

```
clients/web/src/
  app/                 routes (Next.js App Router), thin
  features/
    reader/  author/  library/  school/  shared/
  design-system/       generated tokens and components
  lib/                 api client, auth, i18n, offline, telemetry
```

## Web app (`clients/web`)

| Concern | Approach (proposed) |
| --- | --- |
| Language | JavaScript (ES2023), JSDoc comments for documenting shapes |
| Server data | TanStack Query with the generated API client from OpenAPI specs |
| Forms | Controlled forms with schema validation shared with the API spec |
| Routing | App Router; each account type under its own route group |
| Offline | Service worker; IndexedDB for downloaded books, notes and progress queue |
| Reader | Readium web toolkit (a third-party library may be written in TypeScript; our code stays JavaScript) |
| Internationalisation | Message catalogues per locale; no hard-coded strings |
| Accessibility | Headless accessible primitives; automated checks in CI; keyboard paths for the desk |
| Telemetry | OpenTelemetry web SDK for key journeys; no personal data |

The desk screen is built for keyboard-wedge USB scanners: one focused input, scans end with Enter, nothing steals focus.

## Desktop app (`clients/desktop`)

- Tauri 2 shell around the web app's static build, so desktop reuses the web designs (decided).
- Native extras: title bar and menu, auto-update with signed installers, deep links, file access for imports and exports, offline storage, a scanner-ready indicator.
- Copy protection on desktop uses the same approach as the web reader unless a Readium LCP desktop module is licensed.

## Mobile app (`clients/mobile`)

| Concern | Approach (proposed) |
| --- | --- |
| UI | Compose Multiplatform, shared for Android and iOS; platform look where it matters (back gestures, share sheets, pickers) |
| Networking | Ktor client generated from OpenAPI specs |
| Local database | SQLDelight or Room (multiplatform) for downloads, notes, progress and the notification inbox |
| Reader | Readium Kotlin toolkit on Android and Readium Swift toolkit on iOS, wrapped behind one shared interface |
| Copy protection | Readium LCP production module (after EDRLab certification) |
| Screenshots | Blocked on protected screens on Android with the secure window flag; iOS can't block them fully |
| Camera scanning | Platform barcode scanners wrapped behind one interface |
| Push | FCM (Android), APNs (iOS) |
| Purchases | Hand off to the website until in-app purchase is decided |
| Low-data mode | Covers off, text only, downloads on Wi-Fi only |

## Marketing website (`clients/marketing`)

- Server-rendered public pages (book, author, library) with structured data (`schema.org` Book, Person, Library) and sitemaps for search and answer engines.
- Checkout and membership payment pages used by the mobile hand-off.
- Calls only public, cached API endpoints, plus checkout endpoints.

## Staff admin (`clients/admin`)

- Separate domain and admin gateway; two-step sign-in; IP allowlist or VPN.
- Dense tables with filters, keyboard shortcuts for queues, documents shown beside decision buttons.
- Every action calls services that record to `audit`.

## Shared rules for every client

- Every screen has loading, empty, error and offline states (design doc).
- Every status shows a word and an icon, never colour alone.
- Prices come from the API already including the service fee; clients never calculate fees.
- Text from translation files; layouts tolerate 40% longer text.
- No personal data in client logs or crash reports.

# 0013. Tauri desktop app reusing the web app

- Status: Accepted (Rust desktop decided 2026-12-10; desktop reusing web designs decided 2026-12-14)
- Date: 2026-12-14

## Context

Desktop is used mostly at library desks and by readers who prefer a window app. Designing and building a separate desktop interface would double the work.

## Decision

The desktop app is a Tauri 2 shell around the web app's static build. Native additions only: menus, auto-update, file access, offline storage, scanner readiness.

## Consequences

- The web app behind sign-in must build as static, client-rendered pages.
- Desktop gets web features on the same day.

## Alternatives considered

- A native desktop UI: more work, no clear benefit for these users.

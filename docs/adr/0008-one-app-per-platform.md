# 0008. One app per platform, with four account types

- Status: Accepted (owner's decision, 2026-12-14). Supersedes the 11-app decision of 2026-12-11.
- Date: 2026-12-14

## Context

Eleven separate audience apps meant eleven builds, store listings and update cycles, and people with several roles had to install several apps.

## Decision

One Bibliotheca app on web, desktop and mobile. It shows the interface for the active account type (reader, author, library, school), chosen in an account switcher. The marketing website and the staff admin are separate.

## Consequences

- One sign-in and one install for every role.
- Account types must be separate feature modules, loaded only when used.
- App store review sees one app used by children and adults; children's rules must hold inside it.

## Alternatives considered

- 11 audience apps (the previous decision).

# 0017. A separate internal staff admin app

- Status: Accepted (owner's decision, 2026-12-14)
- Date: 2026-12-14

## Context

Staff can approve libraries, read identity results, issue refunds and access tenant data. A bug in the public app must not reach these powers.

## Decision

The staff admin is a separate Next.js app on its own domain, behind an admin gateway with two-step sign-in and an IP allowlist or VPN. Every action is recorded in `audit`.

## Consequences

- Two web deployments instead of one.
- Staff tooling can be dense and keyboard-driven without affecting the public app.

## Alternatives considered

- Staff screens inside the web app: larger attack surface.

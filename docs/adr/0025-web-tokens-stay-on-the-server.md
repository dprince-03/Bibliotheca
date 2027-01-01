# 0025. The web app keeps sign-in tokens on its server

- Status: Accepted
- Date: 2027-01-01

## Context

`auth` gives a client a 10-minute access token and a long-lived refresh token. Page scripts can read anything kept in browser storage, so one injected script could steal the refresh token and keep the account for months.

## Decision

Chosen by the project owner on 2027-01-01.

- The browser never receives the access token or the refresh token. They stay on the web app's server side.
- The browser holds only a random session ID, in a cookie that page scripts cannot read (`HttpOnly`, `Secure`, `SameSite`).

The details below are proposed:

- The Next.js server of the web app does this work: it keeps the tokens in Redis under the session ID, calls the gateway with the access token, and swaps the refresh token when needed.
- Tokens in Redis are encrypted, and a session there ends when the session in `auth` ends.
- Only one swap runs at a time for a session: `auth` ends a session when its refresh token is used twice.
- Every call that changes something is checked for its origin, because a browser sends cookies by itself.
- The desktop app reuses the web app (ADR 0013) and has no such server. It keeps its refresh token in the operating system's own secure store, as the mobile app does.

## Consequences

- An injected script cannot steal a token. It can still act as the person while the page is open, so the content security policy still matters.
- The browser talks to the web app's own address only, so the API needs no CORS for it and `auth` needs no change.
- The web app's server now holds state and depends on Redis. If Redis loses its data, everyone using the web app signs in again.
- The gateway sees the web server's address, not the visitor's. It must trust the forwarded address from that server only, or all signed-out visitors share one rate limit.

## Alternatives considered

- The refresh token itself in an `HttpOnly` cookie: no server state, but a token still sits in the browser, `auth` must set cookies, and the web app and API must share a parent domain.
- Browser storage: the simplest, but any injected script can read the token.
- The gateway keeps the sessions: one place for every client, but Envoy does not do this by itself.

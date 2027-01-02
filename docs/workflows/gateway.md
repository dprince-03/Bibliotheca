# gateway workflow

The front door. Every request from a client passes it first.

**Built.** Slices 0 to 2. Envoy configuration, no code.

## The whole workflow

```mermaid
sequenceDiagram
  participant C as Client
  participant G as gateway
  participant S as Service
  C->>G: Request to /v1/..., with an access token if signed in
  G->>G: Remove trace and identity headers the client sent
  G->>G: Start a new trace
  G->>G: Clean the path
  alt Path hides a slash or an odd character
    G-->>C: 400
  else Body is over 256 KB
    G-->>C: 413
  else Token is bad, expired, wrongly signed or a service's
    G-->>C: 401
  else Over 600 requests a minute
    G-->>C: 429 with Retry-After
  else No service owns the path
    G-->>C: 404
  end
  G->>S: Forward, with the token and trace
  S->>S: Check the token again, then role and ownership
  alt Refused or invalid
    S-->>C: Problem details with a stable code
  else Accepted
    S-->>C: Answer
  end
```

## Contents

- [Any request to /v1/...](#any-request-to-v1)
- [Platform staff: the admin gateway](#platform-staff-the-admin-gateway)

## Any request to `/v1/...`

Started by: any client, signed in or not.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Clean the path, remove<br/>trace and identity headers<br/>the client sent, and start<br/>a new trace"]
  s0 --> s1
  s2{"Is there no token, or a<br/>good one?"}
  s1 --> s2
  r2("401")
  s2 -->|No| r2
  s3{"Is the caller within 600<br/>requests a minute?"}
  s2 -->|Yes| s3
  r3("429, with Retry-After")
  s3 -->|No| r3
  s4{"Does a service own this<br/>path?"}
  s3 -->|Yes| s4
  r4("404")
  s4 -->|No| r4
  s5["Forward the request, with<br/>the token and trace"]
  s4 -->|Yes| s5
  s6(["The service's own answer"])
  s5 --> s6
```

- A path that hides a slash or an odd character gets 400, and a body over 256 KB gets 413.
- A good token is signed by `auth`, not expired, and made for clients (`aud` is `bibliotheca`). A service's own token is refused.
- The limit counts per account, or per IP address without a token.
- If the rate-limit service is down, requests are let through.
- `/v1/internal/...` has no route, so it is a 404 from outside.

## Platform staff: the admin gateway

Started by: the internal staff admin. A second gateway, on its own domain.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the call come from<br/>an allowed address?"}
  s0 --> s1
  r1("403 NOT_ALLOWED_HERE")
  s1 -->|No| r1
  s2{"Is there no token, or a<br/>good one?"}
  s1 -->|Yes| s2
  r2("401")
  s2 -->|No| r2
  s3{"Is it signing in, or a<br/>token for the platform's<br/>own organisation?"}
  s2 -->|Yes| s3
  r3("403 NOT_ALLOWED_HERE")
  s3 -->|No| r3
  s4{"Is the caller within 600<br/>requests a minute?"}
  s3 -->|Yes| s4
  r4("429, with Retry-After")
  s4 -->|No| r4
  s5{"Is it a path staff need?"}
  s4 -->|Yes| s5
  r5("404")
  s5 -->|No| r5
  s6["Forward the request,<br/>with the token and trace"]
  s5 -->|Yes| s6
  s7(["The service's own answer"])
  s6 --> s7
```

- Staff can sign in, manage platform staff, review registrations, open their documents and read the audit log. Nothing else has a route.
- `auth` gives a token for the platform's organisation only to platform staff who passed two-step sign-in.
- The public gateway refuses that same token with 403, except to switch back, renew or sign out. It has no path to the audit log.
- Without a list of addresses, the admin gateway does not start.

---

[All workflows](README.md) · Service: [`services/gateway`](../../services/gateway/README.md)

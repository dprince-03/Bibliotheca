# email workflow

Sends email and keeps a delivery history.

**Planned.** Slice 1, next to build. No public API. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  n[notification] --> u[(Urgent queue)] --> e[email]
  n --> b[(Bulk queue)] --> e
  e --> p[Email provider]
  p -->|Accepted| h[Delivery history]
  p -->|Keeps failing| f[email.delivery.failed<br/>and the dead-letter queue]
```

## Contents

- [Send an email](#send-an-email)

## Send an email

Started by: a queue, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>email.send.requested.v1,<br/>urgent before bulk"]
  s0 --> s1
  s2{"Was this email sent<br/>before?"}
  s1 --> s2
  r2("Nothing is sent")
  s2 -->|Yes| r2
  s3["Fill in the template"]
  s2 -->|No| s3
  s4["Hand it to the email<br/>provider"]
  s3 --> s4
  s5{"Did the provider take it?"}
  s4 --> s5
  r5("Tried again after 30 s, 2<br/>min, 10 min, 1 h and 6 h.<br/>Then it is set aside, and<br/>staff are alerted")
  s5 -->|No| r5
  s6["Add it to the delivery<br/>history"]
  s5 -->|Yes| s6
  s7(["Sent"])
  s6 --> s7
```

- The address and any secret link are never logged, nor kept after sending.

---

[All workflows](README.md) · Service: [`services/email`](../../services/email/README.md) · Contract: [`contracts/openapi/email/v1.yaml`](../../contracts/openapi/email/v1.yaml)

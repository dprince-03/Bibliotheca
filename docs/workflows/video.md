# video workflow

Video calls and live events.

**Planned.** Release B5. Steps, paths and refusals can change when it is built.

## Contents

- [Join a call or live event](#join-a-call-or-live-event)

## Join a call or live event

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["The host starts it"]
  s0 --> s1
  s2["People join through the<br/>media server"]
  s1 --> s2
  s3{"Does everyone agree to<br/>record?"}
  s2 --> s3
  r3("It is recorded")
  s3 -->|Yes| r3
  s4(["Nothing is recorded"])
  s3 -->|No| s4
```

---

[All workflows](README.md) · Service: [`services/video`](../../services/video/README.md) · Contract: [`contracts/openapi/video/v1.yaml`](../../contracts/openapi/video/v1.yaml)

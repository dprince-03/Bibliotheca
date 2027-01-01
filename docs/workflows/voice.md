# voice workflow

Voice calls, separate from video so one can fail without the other.

**Planned.** Release B5. Steps, paths and refusals can change when it is built.

## Contents

- [Make a voice call](#make-a-voice-call)

## Make a voice call

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it allowed? A child<br/>can't call adults outside<br/>the family"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["The other person answers"]
  s1 -->|Yes| s2
  s3{"Does everyone agree to<br/>record?"}
  s2 --> s3
  r3("It is recorded")
  s3 -->|Yes| r3
  s4(["Nothing is recorded"])
  s3 -->|No| s4
```

---

[All workflows](README.md) · Service: [`services/voice`](../../services/voice/README.md) · Contract: [`contracts/openapi/voice/v1.yaml`](../../contracts/openapi/voice/v1.yaml)

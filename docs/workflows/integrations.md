# integrations workflow

Lets a library's own systems connect.

**Planned.** Release B4. Steps, paths and refusals can change when it is built.

## Contents

- [Make an API key](#make-an-api-key)
- [Receive webhooks](#receive-webhooks)

## Make an API key

Started by: a library on Growth or Network.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the plan include it?"}
  s0 --> s1
  r1("Refused, with an offer to<br/>move up")
  s1 -->|No| r1
  s2["Make a key"]
  s1 -->|Yes| s2
  s3(["The library's system can<br/>call the public API"])
  s2 --> s3
```

## Receive webhooks

Started by: a library on Growth or Network.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Give an address to send<br/>events to"]
  s0 --> s1
  s2["Something happens in the<br/>library"]
  s1 --> s2
  s3["Send a signed message to<br/>that address"]
  s2 --> s3
  s4{"Did it arrive?"}
  s3 --> s4
  r4("Tried again")
  s4 -->|No| r4
  s5(["Shown in the delivery log"])
  s4 -->|Yes| s5
```

---

[All workflows](README.md) · Service: [`services/integrations`](../../services/integrations/README.md) · Contract: [`contracts/openapi/integrations/v1.yaml`](../../contracts/openapi/integrations/v1.yaml)

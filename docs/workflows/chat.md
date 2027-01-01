# chat workflow

Private messages and shared library inboxes.

**Planned.** Release B2. Steps, paths and refusals can change when it is built.

## Contents

- [Send a first message](#send-a-first-message)
- [Write to a library](#write-to-a-library)

## Send a first message

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it allowed? A child<br/>can't message adults<br/>outside the family"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2{"Do they know each other<br/>already?"}
  s1 -->|Yes| s2
  r2("Delivered")
  s2 -->|Yes| r2
  s3["Keep it as a request"]
  s2 -->|No| s3
  s4{"Does the other person<br/>accept?"}
  s3 --> s4
  r4("No conversation starts")
  s4 -->|No| r4
  s5(["A conversation starts"])
  s4 -->|Yes| s5
```

## Write to a library

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Send a message to the<br/>library"]
  s0 --> s1
  s2["It arrives in the<br/>library's shared inbox"]
  s1 --> s2
  s3(["Any librarian there can<br/>answer"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/chat`](../../services/chat/README.md) · Contract: [`contracts/openapi/chat/v1.yaml`](../../contracts/openapi/chat/v1.yaml)

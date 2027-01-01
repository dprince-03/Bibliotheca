# room workflow

Book clubs, with discussion by chapter.

**Planned.** Release B2. Steps, paths and refusals can change when it is built.

## Contents

- [Start a club](#start-a-club)
- [Discuss a chapter](#discuss-a-chapter)

## Start a club

Started by: a reader, library, author or school.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Choose a book and a<br/>schedule"]
  s0 --> s1
  s2["Choose open or private"]
  s1 --> s2
  s3(["Members can join"])
  s2 --> s3
```

## Discuss a chapter

Started by: a member.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Has the member read this<br/>far?"}
  s0 --> s1
  r1("The discussion opens")
  s1 -->|Yes| r1
  s2(["Hidden, so nothing is<br/>spoiled"])
  s1 -->|No| s2
```

---

[All workflows](README.md) · Service: [`services/room`](../../services/room/README.md) · Contract: [`contracts/openapi/room/v1.yaml`](../../contracts/openapi/room/v1.yaml)

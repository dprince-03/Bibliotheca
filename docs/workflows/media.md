# media workflow

Converts and streams audio and video.

**Planned.** Release B5. Steps, paths and refusals can change when it is built.

## Contents

- [Add audio or video](#add-audio-or-video)
- [Play it](#play-it)

## Add audio or video

Started by: an author or a teacher.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Upload it through files"]
  s0 --> s1
  s2["A Rust worker converts it"]
  s1 --> s2
  s3["Add captions"]
  s2 --> s3
  s4(["Ready to stream"])
  s3 --> s4
```

## Play it

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"May they open it? borrow<br/>decides"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2(["It streams, with captions"])
  s1 -->|Yes| s2
```

---

[All workflows](README.md) · Service: [`services/media`](../../services/media/README.md) · Contract: [`contracts/openapi/media/v1.yaml`](../../contracts/openapi/media/v1.yaml)

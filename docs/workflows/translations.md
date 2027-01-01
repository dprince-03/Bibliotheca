# translations workflow

Translates books, with the owner's permission.

**Planned.** Release B6. Steps, paths and refusals can change when it is built.

## Contents

- [Ask for a translation](#ask-for-a-translation)

## Ask for a translation

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Was it translated before?"}
  s0 --> s1
  r1("The stored translation opens")
  s1 -->|Yes| r1
  s2{"Did the rights holder<br/>allow it?"}
  s1 -->|No| s2
  r2("Refused")
  s2 -->|No| r2
  s3["A worker translates it"]
  s2 -->|Yes| s3
  s4["Keep the result"]
  s3 --> s4
  s5(["The translation opens"])
  s4 --> s5
```

---

[All workflows](README.md) · Service: [`services/translations`](../../services/translations/README.md) · Contract: [`contracts/openapi/translations/v1.yaml`](../../contracts/openapi/translations/v1.yaml)

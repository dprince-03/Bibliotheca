# recommendations workflow

Suggests books, and says why.

**Planned.** Release B6. Steps, paths and refusals can change when it is built.

## Contents

- [Suggest books](#suggest-books)

## Suggest books

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Look at what the reader<br/>read and borrowed"]
  s0 --> s1
  s2["Choose books from the<br/>reader's own libraries"]
  s1 --> s2
  s3["Add a reason to each, and<br/>label paid placements"]
  s2 --> s3
  s4(["A list of suggestions"])
  s3 --> s4
```

---

[All workflows](README.md) · Service: [`services/recommendations`](../../services/recommendations/README.md) · Contract: [`contracts/openapi/recommendations/v1.yaml`](../../contracts/openapi/recommendations/v1.yaml)

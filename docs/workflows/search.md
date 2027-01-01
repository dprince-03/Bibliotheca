# search workflow

Finds books across every library, with no account needed.

**Planned.** Slice 3. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  ev([Events from books,<br/>library and borrow]) --> job[Rust worker] --> idx[(Index)]
  who[Anyone] --> ask[Search or suggest] --> idx
  idx --> res[Results, one per ISBN]
```

## Contents

- [Search: search](#search-search)
- [Suggest while typing: suggest](#suggest-while-typing-suggest)
- [Keep the index up to date](#keep-the-index-up-to-date)

## Search: `search`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Take the words and<br/>filters"]
  s0 --> s1
  s2["Search every library's<br/>public listings"]
  s1 --> s2
  s3["Group the results by ISBN"]
  s2 --> s3
  s4["Add which libraries have<br/>it, in which formats"]
  s3 --> s4
  s5(["A page of results"])
  s4 --> s5
```

- Filters: format, subject, language, age rating, availability, free and nearby.
- Availability is a hint. `borrow` checks again before a reservation.

## Suggest while typing: `suggest`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Take the first letters"]
  s0 --> s1
  s2["Find matches in the index"]
  s1 --> s2
  s3(["A short list"])
  s2 --> s3
```

## Keep the index up to date

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive an event from<br/>books, library or borrow"]
  s0 --> s1
  s2["Queue an indexing job for<br/>the Rust worker"]
  s1 --> s2
  s3["Add, change or remove the<br/>listing"]
  s2 --> s3
  s4(["Searches show the change<br/>within seconds"])
  s3 --> s4
```

---

[All workflows](README.md) · Service: [`services/search`](../../services/search/README.md) · Contract: [`contracts/openapi/search/v1.yaml`](../../contracts/openapi/search/v1.yaml)

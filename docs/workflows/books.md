# books workflow

Keeps the catalogue: books, formats, rights, approvals and reviews.

**Planned.** Slice 3, more in slices 6, 8, 9 and 11. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
stateDiagram-v2
  [*] --> Draft
  Draft --> InReview: author submits
  InReview --> ChangesNeeded: staff ask for changes
  ChangesNeeded --> InReview: author submits again
  InReview --> Published: staff approve
  Draft --> Published: library adds its own book
  Published --> Hidden: complaint
  Hidden --> Published: cleared
  Published --> Withdrawn: owner withdraws
  Withdrawn --> [*]
```

## Contents

- [Add one book: books](#add-one-book-books)
- [Import many books: imports](#import-many-books-imports)
- [Send a book for approval: submissions](#send-a-book-for-approval-submissions)
- [Decide a submission](#decide-a-submission)
- [Withdraw a book](#withdraw-a-book)
- [Review a book: reviews](#review-a-book-reviews)
- [When staff act on a complaint](#when-staff-act-on-a-complaint)

## Add one book: `books`

Started by: a librarian.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person work in<br/>this library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Look it up by ISBN, or<br/>type the details"]
  s1 -->|Yes| s2
  s3["Add its formats, people,<br/>rights, age rating and<br/>accessibility details"]
  s2 --> s3
  s4["Publish it in this<br/>library's own catalogue"]
  s3 --> s4
  s5[/"Event:<br/>books.book.published.v1,<br/>for search, store and<br/>borrow"/]
  s4 --> s5
  s6(["It can be found and<br/>borrowed"])
  s5 --> s6
```

## Import many books: `imports`

Started by: a librarian.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Upload a CSV or MARC file<br/>through files"]
  s0 --> s1
  s2["Queue the import for a<br/>Rust worker"]
  s1 --> s2
  s3["Check and add each row"]
  s2 --> s3
  s4(["A report of the rows that<br/>worked and the rows that<br/>failed"])
  s3 --> s4
```

## Send a book for approval: `submissions`

Started by: an author.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Did the author pass the ID<br/>check?"}
  s0 --> s1
  r1("Refused until they do")
  s1 -->|No| r1
  s2{"Are the file, details,<br/>rights and price complete?"}
  s1 -->|Yes| s2
  r2("Saved as a draft")
  s2 -->|No| r2
  s3["Change the status to in<br/>review"]
  s2 -->|Yes| s3
  s4(["Waiting for platform<br/>staff"])
  s3 --> s4
```

## Decide a submission

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Read the book, and<br/>compare it with similar<br/>texts by hand"]
  s0 --> s1
  s2{"Does it need changes?"}
  s1 --> s2
  r2("The author is told what to<br/>change, and can send it<br/>again")
  s2 -->|Yes| r2
  s3["Approve it"]
  s2 -->|No| s3
  s4[/"Event:<br/>books.book.published.v1,<br/>for search, store and<br/>borrow"/]
  s3 --> s4
  s5(["On sale and open to<br/>licences"])
  s4 --> s5
```

## Withdraw a book

Started by: its owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person own the<br/>book?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Change the status to<br/>withdrawn"]
  s1 -->|Yes| s2
  s3[/"Event:<br/>books.book.withdrawn.v1,<br/>for search, store and<br/>borrow"/]
  s2 --> s3
  s4(["No new loans or sales.<br/>Existing ones continue"])
  s3 --> s4
```

## Review a book: `reviews`

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Give 1 to 5 stars, and<br/>words if they like"]
  s0 --> s1
  s2(["Shown with the book"])
  s1 --> s2
```

- Anyone can report a review. `support` can hide it.

## When staff act on a complaint

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>support.content.actioned.v1"]
  s0 --> s1
  s2{"Is it about a book or a<br/>review?"}
  s1 --> s2
  r2("Nothing changes")
  s2 -->|No| r2
  s3["Hide it, or show it again"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>books.book.hidden.v1, if<br/>a book was hidden"/]
  s3 --> s4
  s5(["search and store stop<br/>showing it"])
  s4 --> s5
```

---

[All workflows](README.md) · Service: [`services/books`](../../services/books/README.md) · Contract: [`contracts/openapi/books/v1.yaml`](../../contracts/openapi/books/v1.yaml)

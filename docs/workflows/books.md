# books workflow

Keeps the catalogue: books, formats, rights, approvals and reviews.

**Built** for libraries and schools: books by hand or by ISBN, publishing and withdrawing. Slice 3. **Planned:** imports, with their Rust worker (slice 3); authors' submissions (slice 8); reviews (slice 9); complaints (slice 11).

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
  Withdrawn --> Published: owner shows it again
```

## Contents

- [See a catalogue: GET /v1/books](#see-a-catalogue-get-v1books)
- [See one book: GET /v1/books/{id}](#see-one-book-get-v1booksid)
- [Fill in a book from its ISBN: GET /v1/formats/{isbn}/suggestion](#fill-in-a-book-from-its-isbn-get-v1formatsisbnsuggestion)
- [Add a book: POST /v1/books](#add-a-book-post-v1books)
- [Change a book: PUT /v1/books/{id}](#change-a-book-put-v1booksid)
- [Publish a book: POST /v1/books/{id}/publication](#publish-a-book-post-v1booksidpublication)
- [Withdraw a book: POST /v1/books/{id}/withdrawal](#withdraw-a-book-post-v1booksidwithdrawal)
- [Throw a draft away: DELETE /v1/books/{id}](#throw-a-draft-away-delete-v1booksid)
- [Tell another service about a book: GET /v1/internal/books/{id}](#tell-another-service-about-a-book-get-v1internalbooksid)
- [Import many books: imports](#import-many-books-imports)
- [Send a book for approval: submissions](#send-a-book-for-approval-submissions)
- [Decide a submission](#decide-a-submission)
- [Review a book: reviews](#review-a-book-reviews)
- [When staff act on a complaint](#when-staff-act-on-a-complaint)

## See a catalogue: `GET /v1/books`

Started by: anyone for published books; the staff for their own.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"With tenant_id, or from<br/>someone who works there?"}
  s0 --> s1
  r1("401 or 403")
  s1 -->|No| r1
  s2{"Are the filters, page<br/>size and cursor valid?"}
  s1 -->|Yes| s2
  r2("400")
  s2 -->|No| r2
  s3(["200 with a page, newest<br/>first"])
  s2 -->|Yes| s3
```

- `tenant_id` shows what readers see of that catalogue. Without it, staff see all of their own, drafts too.
- Filters: status (own catalogue only), ISBN and part of a title. Searching every library is `search`.

## See one book: `GET /v1/books/{id}`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it published, or in<br/>their own catalogue?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2(["200 with the book and<br/>its version"])
  s1 -->|Yes| s2
```

## Fill in a book from its ISBN: `GET /v1/formats/{isbn}/suggestion`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it a real ISBN?"}
  s1 -->|Yes| s2
  r2("400 ISBN_INVALID")
  s2 -->|No| r2
  s3["Ask Open Library, for at<br/>most 4 seconds"]
  s2 -->|Yes| s3
  s4{"Did it answer?"}
  s3 --> s4
  r4("503 LOOKUP_UNAVAILABLE")
  s4 -->|No| r4
  s5{"Does it know the ISBN?"}
  s4 -->|Yes| s5
  r5("404 ISBN_NOT_FOUND")
  s5 -->|No| r5
  s6(["200 with what is known,<br/>to check and send on"])
  s5 -->|Yes| s6
```

- Nothing is saved. Open Library learns the ISBN, and nothing about who asks.
- Anyone can edit Open Library, so its words pass the same checks as typed ones. What fails is left out.

## Add a book: `POST /v1/books`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Are the fields valid?"}
  s1 -->|Yes| s2
  r2("400 naming the field,<br/>such as ISBN_INVALID")
  s2 -->|No| r2
  s3{"Is the ISBN new to this<br/>catalogue?"}
  s2 -->|Yes| s3
  r3("409 ISBN_IN_CATALOGUE")
  s3 -->|No| r3
  s4(["201 with a draft"])
  s3 -->|Yes| s4
```

- Only the title must be there. An ISBN belongs to a format, not to the book.
- Catalogues are not shared: two libraries can each have the same ISBN.

## Change a book: `PUT /v1/books/{id}`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it in their<br/>organisation's<br/>catalogue?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Is If-Match the version<br/>they read?"}
  s2 -->|Yes| s3
  r3("412, or 428 with no If-<br/>Match")
  s3 -->|No| r3
  s4{"If readers saw it: still<br/>complete, with every<br/>format?"}
  s3 -->|Yes| s4
  r4("422 BOOK_INCOMPLETE or<br/>FORMAT_IN_USE")
  s4 -->|No| r4
  s5["Replace every field"]
  s4 -->|Yes| s5
  s6[/"If published:<br/>books.book.published.v1<br/>again, with a higher<br/>version"/]
  s5 --> s6
  s7(["200 with the book"])
  s6 --> s7
```

- A published format stays, because copies, licences and loans point at it.

## Publish a book: `POST /v1/books/{id}/publication`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it in their<br/>organisation's<br/>catalogue?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Is it a draft, or<br/>withdrawn?"}
  s2 -->|Yes| s3
  r3("409<br/>BOOK_NOT_PUBLISHABLE.<br/>200 if already published")
  s3 -->|No| r3
  s4{"A language, an age<br/>rating and a format?"}
  s3 -->|Yes| s4
  r4("422 BOOK_INCOMPLETE")
  s4 -->|No| r4
  s5[/"Event:<br/>books.book.published.v1,<br/>for search, store and<br/>borrow"/]
  s4 -->|Yes| s5
  s6(["200. Readers can see it"])
  s5 --> s6
```

- A library publishes its own books. An author's book needs approval first (slice 8).

## Withdraw a book: `POST /v1/books/{id}/withdrawal`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it in their<br/>organisation's<br/>catalogue?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Is it published?"}
  s2 -->|Yes| s3
  r3("409 BOOK_NOT_PUBLISHED.<br/>200 if already withdrawn")
  s3 -->|No| r3
  s4[/"Event:<br/>books.book.withdrawn.v1,<br/>for search, store and<br/>borrow"/]
  s3 -->|Yes| s4
  s5(["200. No new loans or<br/>sales; existing ones<br/>continue"])
  s4 --> s5
```

- It can be published again.

## Throw a draft away: `DELETE /v1/books/{id}`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the catalogue here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it in their<br/>organisation's<br/>catalogue?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Was it never published?"}
  s2 -->|Yes| s3
  r3("409 BOOK_NOT_DRAFT")
  s3 -->|No| r3
  s4(["204, deleted"])
  s3 -->|Yes| s4
```

## Tell another service about a book: `GET /v1/internal/books/{id}`

Started by: `borrow`. Never a client.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it an allowed<br/>service, with its token?"}
  s0 --> s1
  r1("401 or 403")
  s1 -->|No| r1
  s2{"Is there such a book?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3(["200 with the book,<br/>whatever its status"])
  s2 -->|Yes| s3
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

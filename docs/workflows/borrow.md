# borrow workflow

Lends printed books and decides who can open a digital one.

**Built:** copies and how many are available. Slice 3. **Planned:** reservations, loans and fines (slice 5), digital access (slice 6), more in slices 7 and 10.

## The whole workflow

```mermaid
sequenceDiagram
  participant R as Reader
  participant B as borrow
  participant M as membership
  participant N as notification
  participant D as Library desk
  R->>B: POST /v1/reservations (book, branch)
  B->>M: Is this member active?
  B-->>R: Place in the queue
  B-)N: borrow.hold.ready.v1 when a copy is free
  N-)R: Ready to collect
  D->>B: POST /v1/loans (card code, copy barcode)
  B-)N: borrow.loan.started.v1
  N-)R: Reminders before, on and after the due date
  opt Nobody is waiting
    R->>B: Renew
  end
  D->>B: Scan the book to return it
  B->>B: Give the copy to the next person waiting
```

```mermaid
flowchart TD
  ask[POST /v1/access] --> own{Bought by the reader?}
  own -->|Yes| yes[Record the access]
  own -->|No| lib{The library's own book,<br/>and an active member?}
  lib -->|Yes| yes
  lib -->|No| cls{Class licence for<br/>the student's class?}
  cls -->|Yes| yes
  cls -->|No| seat{Licence seat free?}
  seat -->|Yes| yes
  seat -->|All taken| queue[Join the queue<br/>borrow.queue.turn.v1 when it is their turn]
  seat -->|No licence| free{Free read left?<br/>3 in 21 days}
  free -->|Yes| yes
  free -->|No| no[Refused: offer to join or buy]
  yes --> link[files gives a 5-minute link,<br/>or a licence for this device]
```

## Contents

- [Add a copy: POST /v1/copies](#add-a-copy-post-v1copies)
- [See the copies: GET /v1/copies](#see-the-copies-get-v1copies)
- [Move or change a copy: PUT /v1/copies/{id}](#move-or-change-a-copy-put-v1copiesid)
- [Take a copy away: DELETE /v1/copies/{id}](#take-a-copy-away-delete-v1copiesid)
- [Reserve a printed book: reservations](#reserve-a-printed-book-reservations)
- [When a copy is ready](#when-a-copy-is-ready)
- [Lend at the desk: loans](#lend-at-the-desk-loans)
- [Renew: renewals](#renew-renewals)
- [Return at the desk](#return-at-the-desk)
- [Pay or waive a fine: fines](#pay-or-waive-a-fine-fines)
- [Open a digital book: access](#open-a-digital-book-access)
- [Wait for a licence seat: queues](#wait-for-a-licence-seat-queues)
- [Use a licence: licences](#use-a-licence-licences)
- [When something changes elsewhere](#when-something-changes-elsewhere)

## Add a copy: `POST /v1/copies`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the shelves here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is the barcode readable<br/>by a scanner?"}
  s1 -->|Yes| s2
  r2("400 BARCODE_INVALID")
  s2 -->|No| r2
  s3["Ask books about the<br/>book, and library about<br/>the branch"]
  s2 -->|Yes| s3
  s4{"Did both answer?"}
  s3 --> s4
  r4("503 COPY_NOT_CHECKED")
  s4 -->|No| r4
  s5{"Are both theirs, and the<br/>book printed?"}
  s4 -->|Yes| s5
  r5("422 BOOK_NOT_FOUND,<br/>BOOK_NOT_PRINTED or<br/>BRANCH_NOT_FOUND")
  s5 -->|No| r5
  s6{"Is the barcode new here?"}
  s5 -->|Yes| s6
  r6("409 BARCODE_IN_USE")
  s6 -->|No| r6
  s7[/"Event:<br/>borrow.copy.availability-<br/>changed.v1, for search"/]
  s6 -->|Yes| s7
  s8(["201, available"])
  s7 --> s8
```

- The event says how many copies of the book this branch has now. One book's events stay in order.
- Teachers can look, and change nothing.

## See the copies: `GET /v1/copies`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the person work<br/>here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2(["200 with a page, newest<br/>first"])
  s1 -->|Yes| s2
```

- Filters: book, branch, status and barcode. `GET /v1/copies/{id}` shows one.

## Move or change a copy: `PUT /v1/copies/{id}`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the shelves here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it their<br/>organisation's copy?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"If it moves: is the new<br/>branch theirs?"}
  s2 -->|Yes| s3
  r3("422 BRANCH_NOT_FOUND")
  s3 -->|No| r3
  s4{"Is If-Match the version<br/>they read?"}
  s3 -->|Yes| s4
  r4("412, or 428 with no If-<br/>Match")
  s4 -->|No| r4
  s5{"Is it neither reserved<br/>nor on loan?"}
  s4 -->|Yes| s5
  r5("409 COPY_IN_USE")
  s5 -->|No| r5
  s6{"Is the barcode new here?"}
  s5 -->|Yes| s6
  r6("409 BARCODE_IN_USE")
  s6 -->|No| r6
  s7[/"If a count changed:<br/>borrow.copy.availability-<br/>changed.v1, for each<br/>branch"/]
  s6 -->|Yes| s7
  s8(["200 with the copy"])
  s7 --> s8
```

- A person sets available, lost or damaged. Lending sets reserved, on loan and overdue.

## Take a copy away: `DELETE /v1/copies/{id}`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person keep<br/>the shelves here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it their<br/>organisation's copy?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Is it neither reserved<br/>nor on loan?"}
  s2 -->|Yes| s3
  r3("409 COPY_IN_USE")
  s3 -->|No| r3
  s4[/"Event:<br/>borrow.copy.availability-<br/>changed.v1, for search"/]
  s3 -->|Yes| s4
  s5(["204. The barcode can be<br/>used again"])
  s4 --> s5
```

- Its record stays, because past loans point at it.

## Reserve a printed book: `reservations`

Started by: a member.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the membership active?"}
  s0 --> s1
  r1("Refused, with an offer to<br/>join")
  s1 -->|No| r1
  s2["Join the queue for this<br/>book at this branch,<br/>first come first served"]
  s1 -->|Yes| s2
  s3{"Is a copy free now?"}
  s2 --> s3
  r3("Ready to collect")
  s3 -->|Yes| r3
  s4(["The reader's place in the<br/>queue"])
  s3 -->|No| s4
```

## When a copy is ready

Started by: borrow itself, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Give the returned copy to<br/>the first person waiting"]
  s0 --> s1
  s2["Start the days to<br/>collect, 3 unless the<br/>library changed it"]
  s1 --> s2
  s3[/"Event:<br/>borrow.hold.ready.v1, for<br/>notification"/]
  s2 --> s3
  s4{"Not collected in time?"}
  s3 --> s4
  r4("Passed to the next person")
  s4 -->|Yes| r4
  s5(["Collected at the desk"])
  s4 -->|No| s5
```

## Lend at the desk: `loans`

Started by: a librarian.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the desk online?"}
  s0 --> s1
  r1("Lending is paused, and the<br/>screen says so")
  s1 -->|No| r1
  s2["Scan the reader's card or<br/>code, then the book"]
  s1 -->|Yes| s2
  s3{"Is the membership active<br/>and the reader under the<br/>limit?"}
  s2 --> s3
  r3("Refused, with the reason")
  s3 -->|No| r3
  s4{"Is the copy free, or held<br/>for this reader?"}
  s3 -->|Yes| s4
  r4("Refused")
  s4 -->|No| r4
  s5["Start the loan and set<br/>the due date"]
  s4 -->|Yes| s5
  s6[/"Event:<br/>borrow.loan.started.v1,<br/>for notification and<br/>analytics"/]
  s5 --> s6
  s7(["Lent. It can be undone<br/>for 2 minutes"])
  s6 --> s7
```

- The database allows one active loan per copy, so two desks can't lend it twice.
- A double scan never makes two loans.

## Renew: `renewals`

Started by: a member.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are there renewals left?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2{"Is nobody waiting for the<br/>book?"}
  s1 -->|Yes| s2
  r2("Refused")
  s2 -->|No| r2
  s3["Move the due date"]
  s2 -->|Yes| s3
  s4(["Renewed"])
  s3 --> s4
```

## Return at the desk

Started by: a librarian.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Scan the book"]
  s0 --> s1
  s2["End the loan"]
  s1 --> s2
  s3["If it is late and the<br/>library charges fines,<br/>add one. Never for a<br/>child"]
  s2 --> s3
  s4[/"Event:<br/>borrow.book.returned.v1"/]
  s3 --> s4
  s5(["Given to the next person<br/>waiting, or back on the<br/>shelf"])
  s4 --> s5
```

## Pay or waive a fine: `fines`

Started by: a member, or a librarian.

```mermaid
flowchart TD
  s0(["Request"])
  s1["See the fine. It is never<br/>more than the price of a<br/>new copy"]
  s0 --> s1
  s2{"Does the librarian waive<br/>it?"}
  s1 --> s2
  r2("Closed, nothing to pay")
  s2 -->|Yes| r2
  s3["Pay it. There is no<br/>platform fee"]
  s2 -->|No| s3
  s4(["Closed"])
  s3 --> s4
```

## Open a digital book: `access`

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Check the ways in, in<br/>order"]
  s0 --> s1
  s2{"Bought, the library's own<br/>book, or a class licence?"}
  s1 --> s2
  r2("Opens now")
  s2 -->|Yes| r2
  s3{"Is a licence seat free?"}
  s2 -->|No| s3
  r3("Opens now")
  s3 -->|Yes| r3
  s4{"Is there a licence, but<br/>every seat is taken?"}
  s3 -->|No| s4
  r4("The reader joins the queue")
  s4 -->|Yes| r4
  s5{"Is one of 3 free reads in<br/>21 days left, for a book<br/>that allows it?"}
  s4 -->|No| s5
  r5("Opens now")
  s5 -->|Yes| r5
  s6(["Refused, with an offer to<br/>join or buy"])
  s5 -->|No| s6
```

- When it opens, `borrow` records the access and `files` gives a 5-minute link, or a licence for this device.

## Wait for a licence seat: `queues`

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Keep a place in the queue"]
  s0 --> s1
  s2["A seat becomes free"]
  s1 --> s2
  s3[/"Event:<br/>borrow.queue.turn.v1, for<br/>notification"/]
  s2 --> s3
  s4(["The reader is told it is<br/>their turn"])
  s3 --> s4
```

## Use a licence: `licences`

Started by: a library or school.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Buy a licence in store"]
  s0 --> s1
  s2["borrow receives<br/>store.order.completed.v1"]
  s1 --> s2
  s3["Add the licence: one copy<br/>at a time, or a whole<br/>class"]
  s2 --> s3
  s4(["Readers can open the book<br/>until the licence ends"])
  s3 --> s4
```

## When something changes elsewhere

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Which event is it?"]
  s0 --> s1
  s2["store.order.completed.v1:<br/>open bought books"]
  s1 --> s2
  s3["store.order.refunded.v1:<br/>close them again"]
  s1 --> s3
  s4["classroom.enrolment<br/>events: give or end class<br/>access"]
  s1 --> s4
  s5["membership events: give<br/>or end member access"]
  s1 --> s5
  s6["books.book.withdrawn.v1:<br/>stop new loans"]
  s1 --> s6
  s7(["Done. A repeat changes<br/>nothing"])
  s2 --> s7
  s3 --> s7
  s4 --> s7
  s5 --> s7
  s6 --> s7
```

---

[All workflows](README.md) · Service: [`services/borrow`](../../services/borrow/README.md) · Contract: [`contracts/openapi/borrow/v1.yaml`](../../contracts/openapi/borrow/v1.yaml)

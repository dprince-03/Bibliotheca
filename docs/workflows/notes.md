# notes workflow

Keeps highlights, notes and bookmarks.

**Planned.** Slice 6. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  write[Reader highlights,<br/>writes or bookmarks] --> device[Saved on the device] --> sync[Synced when online]
  sync --> all[On every device]
  sync --> export[Exported with citations]
```

## Contents

- [Add a note, highlight or bookmark: notes, highlights, bookmarks](#add-a-note-highlight-or-bookmark-notes-highlights-bookmarks)
- [Change or delete one](#change-or-delete-one)
- [Export: exports](#export-exports)
- [When an account is deleted](#when-an-account-is-deleted)

## Add a note, highlight or bookmark: `notes`, `highlights`, `bookmarks`

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Save it on the device,<br/>tied to its place in the<br/>book"]
  s0 --> s1
  s2{"Is the device offline?"}
  s1 --> s2
  r2("Kept, and sent later")
  s2 -->|Yes| r2
  s3["Send it to notes"]
  s2 -->|No| s3
  s4(["On every device"])
  s3 --> s4
```

- Notes are private. Parents, teachers and librarians never see them.
- They stay after a loan or licence ends.

## Change or delete one

Started by: the reader who made it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it theirs?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Change or delete it"]
  s1 -->|Yes| s2
  s3(["The same on every device"])
  s2 --> s3
```

## Export: `exports`

Started by: a reader.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Choose a book, and APA or<br/>MLA"]
  s0 --> s1
  s2["Put the notes together<br/>with their citations"]
  s1 --> s2
  s3(["A file to download"])
  s2 --> s3
```

- The name `exports` clashes with `users`: open question 27.

## When an account is deleted

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>users.account.deleted.v1"]
  s0 --> s1
  s2["Erase everything the<br/>person wrote"]
  s1 --> s2
  s3(["Done"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/notes`](../../services/notes/README.md) · Contract: [`contracts/openapi/notes/v1.yaml`](../../contracts/openapi/notes/v1.yaml)

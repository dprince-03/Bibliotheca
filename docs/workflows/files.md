# files workflow

Keeps every file, checks it, and gives short-lived links.

**Built**, except the Rust worker that scans files (`feat/s2-files-workers`). Slice 2. Protected books come in slice 6.

## The whole workflow

```mermaid
sequenceDiagram
  participant C as Client
  participant F as files
  participant S as Object storage
  participant W as Rust worker
  participant L as Owning service
  C->>F: I want to upload this type and size
  F-->>C: A link for 15 minutes
  C->>S: The file, straight to quarantine
  C->>F: It is uploaded
  F->>S: Copy it out of the link's reach
  F-)W: files.scan.requested.v1
  W->>S: Read the copy and scan it
  W-)F: files.scan-record.requested.v1, clean or not
  F->>S: If clean, copy it to the documents bucket
  F-)L: files.file.ready.v1 or files.file.blocked.v1
  L->>F: Claim the file
  C->>F: I want to download it
  F->>L: May this person have it?
  F-->>C: A link for 5 minutes
```

The worker, and the calls that `library` makes and answers, are built on their own branches in slice 2. Until the worker is, every upload stays "checking".

## Contents

- [Ask to upload: POST /v1/uploads](#ask-to-upload-post-v1uploads)
- [Say it is uploaded: POST /v1/uploads/{id}/completion](#say-it-is-uploaded-post-v1uploadsidcompletion)
- [See how an upload is doing: GET /v1/uploads/{id}](#see-how-an-upload-is-doing-get-v1uploadsid)
- [Delete an upload: DELETE /v1/uploads/{id}](#delete-an-upload-delete-v1uploadsid)
- [Get a download link: POST /v1/files/{id}/links](#get-a-download-link-post-v1filesidlinks)
- [Start using a file: PUT /v1/internal/files/{id}/claim](#start-using-a-file-put-v1internalfilesidclaim)
- [Delete a file: DELETE /v1/internal/files/{id}](#delete-a-file-delete-v1internalfilesid)
- [When a scan is answered](#when-a-scan-is-answered)
- [When no answer comes](#when-no-answer-comes)
- [Clean up](#clean-up)
- [When an account is erased](#when-an-account-is-erased)
- [Open a protected book: lcp-licences](#open-a-protected-book-lcp-licences)

## Ask to upload: `POST /v1/uploads`

Started by: anyone signed in.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"A known purpose, a type<br/>it allows, and up to 10<br/>MB?"}
  s0 --> s1
  r1("400 PURPOSE_INVALID,<br/>CONTENT_TYPE_NOT_ALLOWED<br/>or SIZE_NOT_ALLOWED")
  s1 -->|No| r1
  s2{"Under 50 uploads today?"}
  s1 -->|Yes| s2
  r2("429 TOO_MANY_UPLOADS")
  s2 -->|No| r2
  s3["Sign a link for exactly<br/>that type and size"]
  s2 -->|Yes| s3
  s4(["201 with the link, which<br/>lasts 15 minutes"])
  s3 --> s4
```

- The only purpose now is `library_document`: a PDF, JPEG or PNG, for `library`.
- The client sends the file straight to storage with the link. Storage refuses another type, size or place.
- The file name is never asked for, because names often hold people's names.

## Say it is uploaded: `POST /v1/uploads/{id}/completion`

Started by: the person who uploaded it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Did this person ask for<br/>it, and is it still<br/>there?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2{"Did the file reach<br/>storage?"}
  s1 -->|Yes| s2
  r2("409 NOT_UPLOADED")
  s2 -->|No| r2
  s3["Copy it to a place the<br/>link can't reach"]
  s2 -->|Yes| s3
  s4["Queue<br/>files.scan.requested.v1,<br/>for the Rust worker"]
  s3 --> s4
  s5(["200, being checked"])
  s4 --> s5
```

- The copy is what gets scanned, so nobody can swap the file after the check.
- A file of another size is refused with 422 `SIZE_MISMATCH`.
- Calling it again changes nothing.
- If the queue is down, the answer is the same and the job is sent later.
- If storage does not answer: 503 `STORAGE_UNAVAILABLE`, or 504 from the gateway. Try again.

## See how an upload is doing: `GET /v1/uploads/{id}`

Started by: the person who uploaded it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Did this person ask for<br/>it, and is it still<br/>there?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2(["200: waiting, checking,<br/>ready, or blocked with a<br/>reason code"])
  s1 -->|Yes| s2
```

## Delete an upload: `DELETE /v1/uploads/{id}`

Started by: the person who uploaded it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Did this person ask for<br/>it, and is it still<br/>there?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2{"Is no service using it<br/>yet?"}
  s1 -->|Yes| s2
  r2("409 FILE_IN_USE")
  s2 -->|No| r2
  s3(["204. Storage is cleared<br/>soon after"])
  s2 -->|Yes| s3
```

## Get a download link: `POST /v1/files/{id}/links`

Started by: anyone signed in.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is there a file that<br/>passed its checks?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2["Ask the owning service,<br/>with a service token"]
  s1 -->|Yes| s2
  s3{"Did it answer?"}
  s2 --> s3
  r3("503 ACCESS_NOT_CHECKED")
  s3 -->|No| r3
  s4{"Did it say yes?"}
  s3 -->|Yes| s4
  r4("404, the same as for no<br/>file")
  s4 -->|No| r4
  s5[/"Event:<br/>audit.action.recorded.v1,<br/>for audit"/]
  s4 -->|Yes| s5
  s6(["201 with a link that<br/>lasts 5 minutes"])
  s5 --> s6
```

- The uploader is asked about like anyone else.
- The browser saves the file and never opens it on a page of ours.
- `library` answers this question once `feat/s2-library-files` is built. Until then nobody gets a link.

## Start using a file: `PUT /v1/internal/files/{id}/claim`

Started by: the owning service, never a client.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the caller a service<br/>that may call files?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2{"Is it this service's<br/>kind of file, uploaded<br/>by the person named?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Has it passed its<br/>checks?"}
  s2 -->|Yes| s3
  r3("409 FILE_NOT_READY")
  s3 -->|No| r3
  s4(["200 with its type and<br/>size. It now stays until<br/>the service deletes it"])
  s3 -->|Yes| s4
```

- The gateway routes nothing to this call.
- Claiming twice is fine.

## Delete a file: `DELETE /v1/internal/files/{id}`

Started by: the owning service, never a client.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the caller a service<br/>that may call files?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2["Mark it removed, if it<br/>is this service's"]
  s1 -->|Yes| s2
  s3(["204, also when there was<br/>nothing to delete"])
  s2 --> s3
```

## When a scan is answered

Started by: RabbitMQ, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive files.scan-<br/>record.requested.v1"]
  s0 --> s1
  s2{"Is this file waiting,<br/>and is the answer about<br/>the copy we asked about?"}
  s1 --> s2
  r2("Ignored")
  s2 -->|No| r2
  s3{"Is it clean?"}
  s2 -->|Yes| s3
  r3("files.file.blocked.v1<br/>with a reason code")
  s3 -->|No| r3
  s4["Copy it to the documents<br/>bucket"]
  s3 -->|Yes| s4
  s5[/"Event:<br/>files.file.ready.v1, for<br/>the owning service"/]
  s4 --> s5
  s6(["The owning service can<br/>use it"])
  s5 --> s6
```

- An answer that cannot be read goes to the dead-letter queue.
- The worker has no access to the database.

## When no answer comes

Started by: a timer, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1{"Has the file waited 10<br/>minutes?"}
  s0 --> s1
  r1("Wait")
  s1 -->|No| r1
  s2["Ask for the scan again"]
  s1 -->|Yes| s2
  s3(["Wait twice as long each<br/>time, up to a day"])
  s2 --> s3
```

- A file is never let through, or refused, because a scan is late.

## Clean up

Started by: a timer, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Find uploads never<br/>finished 1 hour after<br/>their link ended"]
  s0 --> s1
  s2["Find files nobody<br/>claimed, and refused<br/>files, after 30 days"]
  s1 --> s2
  s3["Delete them from storage"]
  s2 --> s3
  s4(["The record goes last,<br/>once storage is clear"])
  s3 --> s4
```

## When an account is erased

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>users.account.deleted.v1"]
  s0 --> s1
  s2["Remove the person's<br/>files that no service<br/>uses"]
  s1 --> s2
  s3(["Files in use stay until<br/>their owning service<br/>deletes them"])
  s2 --> s3
```

## Open a protected book: `lcp-licences`

**Planned**, slice 6. Started by: borrow, for a reader's device.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Has the reader used fewer<br/>than 5 devices?"}
  s0 --> s1
  r1("Refused until a device is<br/>removed")
  s1 -->|No| r1
  s2["Make a licence for this<br/>reader and device"]
  s1 -->|Yes| s2
  s3(["The app can open the<br/>book, also offline for 30<br/>days"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/files`](../../services/files/README.md) · Contract: [`contracts/openapi/files/v1.yaml`](../../contracts/openapi/files/v1.yaml)

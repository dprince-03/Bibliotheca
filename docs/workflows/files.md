# files workflow

Keeps every file, checks it, and gives short-lived links.

**Planned.** Slice 2, more in slice 6. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  ask[Client asks to upload] --> url[files gives a<br/>short-lived upload link]
  url --> store[(Object storage)]
  store --> scan[Rust worker: virus,<br/>type and size checks]
  scan -->|Clean| ready[files.file.ready.v1]
  scan -->|Refused| blocked[files.file.blocked.v1]
  ready --> own[The owning service uses the file ID]
  dl[Client asks to download] --> may{files asks the owning<br/>service: may they?}
  may -->|Yes| link[Link that lasts 5 minutes]
  may -->|No| no[403]
```

## Contents

- [Upload a file: uploads](#upload-a-file-uploads)
- [Check a file](#check-a-file)
- [Get a download link: links](#get-a-download-link-links)
- [Open a protected book: lcp-licences](#open-a-protected-book-lcp-licences)

## Upload a file: `uploads`

Started by: a signed-in person, for a service that owns the result.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Ask for an upload, with<br/>the kind and size"]
  s0 --> s1
  s2{"Are the kind and size<br/>allowed?"}
  s1 --> s2
  r2("Refused")
  s2 -->|No| r2
  s3["Give a short-lived upload<br/>link"]
  s2 -->|Yes| s3
  s4["The client uploads<br/>straight to storage"]
  s3 --> s4
  s5["Queue a check by a Rust<br/>worker"]
  s4 --> s5
  s6(["Waiting for the check"])
  s5 --> s6
```

## Check a file

Started by: a worker, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>files.scan.requested.v1"]
  s0 --> s1
  s2{"Is it free of viruses, and<br/>the right type and size?"}
  s1 --> s2
  r2("files.file.blocked.v1, and<br/>the owning service is told")
  s2 -->|No| r2
  s3["For an EPUB or PDF, read<br/>its details"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>files.file.ready.v1, for<br/>the owning service"/]
  s3 --> s4
  s5(["The owning service can<br/>use the file ID"])
  s4 --> s5
```

## Get a download link: `links`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Ask for a file"]
  s0 --> s1
  s2["Ask the service that owns<br/>it whether this person<br/>may have it"]
  s1 --> s2
  s3{"May they?"}
  s2 --> s3
  r3("Refused")
  s3 -->|No| r3
  s4(["A link that lasts 5<br/>minutes"])
  s3 -->|Yes| s4
```

## Open a protected book: `lcp-licences`

Started by: borrow, for a reader's device.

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

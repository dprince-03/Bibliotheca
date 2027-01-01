# reading workflow

Remembers where each reader is in each book.

**Planned.** Slice 6. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  app[App or web reader] -->|every 30 seconds,<br/>and on close| save[Save the place]
  save --> sync[Same place on<br/>every device]
  save --> day([Daily summary]) --> others[analytics and classroom]
```

## Contents

- [Save my place: progress](#save-my-place-progress)
- [Continue on another device: progress](#continue-on-another-device-progress)
- [Read offline](#read-offline)
- [Send the day's summary](#send-the-days-summary)

## Save my place: `progress`

Started by: the reader app.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Send the place in the<br/>book, at most every 30<br/>seconds and on close"]
  s0 --> s1
  s2["Keep the furthest place<br/>for each device"]
  s1 --> s2
  s3["Add to the day's reading<br/>time"]
  s2 --> s3
  s4["If this was the end of<br/>the book, send<br/>reading.book.finished.v1"]
  s3 --> s4
  s5(["Saved"])
  s4 --> s5
```

## Continue on another device: `progress`

Started by: the reader app, when a book opens.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Compare this device's<br/>place with the newest one"]
  s0 --> s1
  s2{"Are they the same?"}
  s1 --> s2
  r2("The book opens there")
  s2 -->|Yes| r2
  s3["Ask #quot;Continue from page<br/>112?#quot;"]
  s2 -->|No| s3
  s4(["The book opens where the<br/>reader chooses"])
  s3 --> s4
```

## Read offline

Started by: the reader app.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Was the licence checked in<br/>the last 30 days?"}
  s0 --> s1
  r1("The app must go online first")
  s1 -->|No| r1
  s2["Read, and keep the place<br/>on the device"]
  s1 -->|Yes| s2
  s3["Send it when online again"]
  s2 --> s3
  s4(["Every device is up to<br/>date"])
  s3 --> s4
```

## Send the day's summary

Started by: a daily job, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Add up each reader's<br/>minutes"]
  s0 --> s1
  s2[/"Event:<br/>reading.daily.completed.v1,<br/>for analytics and<br/>classroom"/]
  s1 --> s2
  s3(["Done"])
  s2 --> s3
```

- The name `sessions` clashes with `auth`: open question 27.

---

[All workflows](README.md) · Service: [`services/reading`](../../services/reading/README.md) · Contract: [`contracts/openapi/reading/v1.yaml`](../../contracts/openapi/reading/v1.yaml)

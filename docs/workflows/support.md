# support workflow

Handles help requests, reports and appeals.

**Planned.** Slice 11. Steps, paths and refusals can change when it is built.

## The whole workflow

```mermaid
flowchart LR
  rep[Someone reports content] --> created[support.report.created.v1]
  created --> staff{Staff review}
  staff -->|Nothing wrong| close[Close the report]
  staff -->|Warn, hide, suspend or ban| act[support.content.actioned.v1]
  act --> hide[books or classroom<br/>hides the content]
  act --> appeal{One appeal?}
  appeal -->|Yes| other[A different reviewer decides]
  appeal -->|No| final[The decision stands]
```

## Contents

- [Ask for help: tickets](#ask-for-help-tickets)
- [Report something: reports](#report-something-reports)
- [Act on a report: actions](#act-on-a-report-actions)
- [Appeal: appeals](#appeal-appeals)

## Ask for help: `tickets`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Describe the problem"]
  s0 --> s1
  s2["Staff take the ticket"]
  s1 --> s2
  s3{"Do staff need an answer?"}
  s2 --> s3
  r3("Waiting for you, until the<br/>person replies")
  s3 -->|Yes| r3
  s4(["Resolved"])
  s3 -->|No| s4
```

## Report something: `reports`

Started by: anyone who sees a problem.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Choose what is wrong with<br/>a book, review, message,<br/>post, profile or material"]
  s0 --> s1
  s2[/"Event:<br/>support.report.created.v1,<br/>for notification"/]
  s1 --> s2
  s3(["Waiting for staff"])
  s2 --> s3
```

- A copyright complaint can hide a book while staff look at it.

## Act on a report: `actions`

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is something wrong?"}
  s0 --> s1
  r1("Report closed")
  s1 -->|No| r1
  s2["Warn, hide, suspend or<br/>ban"]
  s1 -->|Yes| s2
  s3[/"Event:<br/>support.content.actioned.v1,<br/>for books and classroom"/]
  s2 --> s3
  s4(["The owner is told, and<br/>can appeal once"])
  s3 --> s4
```

- The action is recorded in `audit`.

## Appeal: `appeals`

Started by: the person it was done to.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is this their first<br/>appeal?"}
  s0 --> s1
  r1("Refused, the decision stands")
  s1 -->|No| r1
  s2["A different member of<br/>staff looks again"]
  s1 -->|Yes| s2
  s3{"Was the first decision<br/>right?"}
  s2 --> s3
  r3("The action is undone")
  s3 -->|No| r3
  s4(["The decision stands"])
  s3 -->|Yes| s4
```

---

[All workflows](README.md) · Service: [`services/support`](../../services/support/README.md) · Contract: [`contracts/openapi/support/v1.yaml`](../../contracts/openapi/support/v1.yaml)

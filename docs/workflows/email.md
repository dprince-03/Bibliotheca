# email workflow

Sends email and keeps a delivery history.

**Built** in slice 1. No public API: it works from queues and events.

## The whole workflow

```mermaid
flowchart LR
  n[notification] --> u[(Urgent queue)] --> e[email]
  n --> b[(Bulk queue)] --> e
  e --> p[Email provider]
  e --> h[(Delivery history)]
  e -->|"Could not send"| w[(Waiting queues<br/>30 s to 6 h)]
  w --> u
  w --> b
  e -->|"Given up"| f[email.delivery.failed.v1<br/>and the dead-letter queue]
```

## Contents

- [Send an email](#send-an-email)
- [Erase a deleted person's history](#erase-a-deleted-persons-history)

## Send an email

Started by: a job on a queue, not a client. Urgent and bulk jobs have separate workers, so bulk email never holds up a password reset.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>email.send.requested.v1"]
  s0 --> s1
  c1{"Can the job be read?"}
  s1 --> c1
  r1("Set aside in the dead-letter<br/>queue for staff")
  c1 -->|No| r1
  c2{"Was this email sent<br/>before?"}
  c1 -->|Yes| c2
  r2("Nothing is sent")
  c2 -->|Yes| r2
  s3["Fill in the words, in the<br/>person's language or English"]
  c2 -->|No| s3
  c0{"Do we know this email,<br/>with its link if it needs one?"}
  s3 --> c0
  s4["Hand it to the provider,<br/>with its ID so a repeat is<br/>sent once"]
  c0 -->|Yes| s4
  c3{"Did the provider take it?"}
  s4 --> c3
  s5["Mark it sent in the history"]
  c3 -->|Yes| s5
  e5(["Sent"])
  s5 --> e5
  c4{"Is a wait left?<br/>30 s, 2 min, 10 min,<br/>1 h, 6 h"}
  c3 -->|"Not now"| c4
  r4("Waits, then starts again")
  c4 -->|Yes| r4
  s6["Mark it failed and send<br/>email.delivery.failed.v1"]
  c4 -->|No| s6
  c3 -->|"Never"| s6
  c0 -->|No| s6
  c5{"Is the address the<br/>problem?"}
  s6 --> c5
  r5("The job is dropped, with<br/>the address in it")
  c5 -->|Yes| r5
  r6("Set aside in the dead-letter<br/>queue for staff")
  c5 -->|No| r6
```

- The address and any secret link are never logged, and never in the history or the event.
- The provider remembers an email's ID for 24 hours, which covers every wait.

## Erase a deleted person's history

Started by: an event, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>users.account.deleted.v1"]
  s0 --> s1
  s2["Delete the person's rows from<br/>the delivery history"]
  s1 --> s2
  s3(["Erased"])
  s2 --> s3
```

- Apart from this, every row goes after 90 days.

---

[All workflows](README.md) · Service: [`services/email`](../../services/email/README.md) · Contract: [`contracts/openapi/email/v1.yaml`](../../contracts/openapi/email/v1.yaml)

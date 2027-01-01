# App flow

How a request, an event or a job moves through Bibliotheca: the whole application in one flow. Each API has its own file in [workflows/](workflows/README.md).

Rules behind the flows are in [SYSTEM_DESIGN.md](SYSTEM_DESIGN.md), message names in [EVENTS_AND_JOBS.md](EVENTS_AND_JOBS.md), exact requests and answers in `contracts/openapi/`, and the order of work in [BUILD_PLAN.md](BUILD_PLAN.md). When a flow changes, change it here in the same pull request.

## Contents

1. [The whole application](#1-the-whole-application)
2. [What every request goes through](#2-what-every-request-goes-through)
3. [The workflow of each API](#3-the-workflow-of-each-api)

## 1. The whole application

Every person starts with one account, then takes one or more roles. Solid boxes are built; dashed boxes are planned. A visitor can also search without an account.

```mermaid
flowchart TD
  visitor([Visitor]) --> signup[Sign up, verify email<br/>auth]
  signup --> signin[Sign in<br/>auth]
  signin --> me[Profile and settings<br/>users]
  signin --> role{Which role?<br/>auth}

  subgraph supply [Libraries, authors and schools]
    lib[Library registers<br/>library]
    author[Author is checked<br/>authors]
    school[School registers<br/>library]
    review[Platform staff approve<br/>staff admin]
    cat[Add or publish books<br/>books and files]
    classes[Classes and assignments<br/>classroom]
    lib & author & school --> review
    review --> cat
    review --> classes
  end

  subgraph use [Readers and students]
    find[Search<br/>search]
    join[Join a library<br/>membership]
    buy[Buy<br/>store and payments]
    print[Borrow a printed book<br/>borrow]
    open[Open a digital book<br/>borrow and files]
    read[Read and take notes<br/>reading and notes]
    find --> join & buy
    join --> print & open
    buy --> open
    open --> read
  end

  subgraph behind [Behind every step]
    tell[Tell people<br/>notification] --> email[Send email<br/>email]
    audit[Record sensitive actions<br/>audit]
    money[Ledger, receipts, payouts<br/>ledger, invoice, payments]
    dash[Dashboards<br/>analytics]
    help[Help and moderation<br/>support]
  end

  role -->|Library, author<br/>or school staff| supply
  role -->|Reader or student| use
  cat --> find
  classes --> open
  supply -. events .-> behind
  use -. events .-> behind

  classDef planned stroke-dasharray: 5 5
  class lib,author,school,review,cat,classes,find,join,buy,print,open,read,email,money,dash,help planned
```

The same story in words:

1. **Arrive.** A visitor searches without an account, or signs up.
2. **Account.** `auth` creates the account and `notification` queues the verification email. `users` creates the person. Signing in starts a session.
3. **Role.** Everyone is a reader. The account switcher moves a person into a library, author or school role, which needs two-step sign-in.
4. **Supply.** Libraries, authors and schools are approved by platform staff, then add books. Approved books reach `search`.
5. **Use.** Readers join libraries, borrow printed books, open digital ones, read and take notes. Students do the same through their class.
6. **Money.** One checkout pays several sellers. `ledger` records it, `invoice` issues the receipt, and sellers are paid weekly.
7. **Around all of it.** `notification` tells people, `audit` records sensitive actions, `analytics` counts, and `support` handles problems.
8. **Leave.** Deleting an account waits 30 days, then one event tells every service to erase that person's data.

### How services talk

```mermaid
flowchart LR
  client[Client] -->|REST| gw[gateway]
  gw -->|REST /v1| a[Service]
  a -->|REST, when it needs an answer now| b[Another service]
  a -->|same transaction| db[(Own database<br/>and outbox)]
  db -->|relay| k[(Kafka events)]
  k --> c[Any number of listeners]
  a -->|one unit of work| r[(RabbitMQ jobs)]
  r --> w[One worker]
```

## 2. What every request goes through

**Built.** The gateway is configuration, not code. It owns no data except rate-limit counters.

```mermaid
sequenceDiagram
  participant C as Client
  participant G as gateway
  participant S as Service
  C->>G: Request to /v1/..., with an access token if signed in
  G->>G: Remove trace and identity headers the client sent
  G->>G: Start a new trace
  alt Token is bad, expired or wrongly signed
    G-->>C: 401
  else Over 600 requests a minute
    G-->>C: 429 with Retry-After
  else No service owns the path
    G-->>C: 404
  end
  G->>S: Forward, with the token and trace
  S->>S: Check the token again, then role and ownership
  alt Refused or invalid
    S-->>C: Problem details with a stable code
  else Accepted
    S-->>C: Answer
  end
```

- A request with no token passes the gateway, because sign-up and search need none. The service refuses it if the path needs one.
- The limit counts per account, or per IP address without a token. If the rate-limit service is down, requests are let through.
- Paths under `/v1/internal/` are for other services only, with a service token that lasts one minute.

## 3. The workflow of each API

Each file shows every call of that API, step by step.

- **Built:** [gateway](workflows/gateway.md), [auth](workflows/auth.md), [users](workflows/users.md), [notification](workflows/notification.md), [audit](workflows/audit.md)
- **Planned for release 1:** [library](workflows/library.md), [files](workflows/files.md), [books](workflows/books.md), [search](workflows/search.md), [membership](workflows/membership.md), [borrow](workflows/borrow.md), [reading](workflows/reading.md), [notes](workflows/notes.md), [store](workflows/store.md), [inventory](workflows/inventory.md), [payments](workflows/payments.md), [ledger](workflows/ledger.md), [invoice](workflows/invoice.md), [authors](workflows/authors.md), [classroom](workflows/classroom.md), [support](workflows/support.md), [analytics](workflows/analytics.md), [email](workflows/email.md)
- **Planned after release 1:** [chat](workflows/chat.md), [room](workflows/room.md), [awards](workflows/awards.md), [marketing](workflows/marketing.md), [integrations](workflows/integrations.md), [media](workflows/media.md), [video](workflows/video.md), [voice](workflows/voice.md), [recommendations](workflows/recommendations.md), [translations](workflows/translations.md)

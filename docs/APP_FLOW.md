# App flow

How a request, an event or a job moves through Bibliotheca: first the whole application in one flow, then each API on its own.

- **Built** flows describe the code as it is on the date in `CHANGELOG.md`.
- **Planned** flows describe what the docs say will be built. Their services are runnable shells today. Paths and steps can change when the slice is built.

Rules behind the flows are in [SYSTEM_DESIGN.md](SYSTEM_DESIGN.md), message names in [EVENTS_AND_JOBS.md](EVENTS_AND_JOBS.md), exact requests and answers in `contracts/openapi/`, and the order of work in [BUILD_PLAN.md](BUILD_PLAN.md). When a flow changes, change it here in the same pull request.

## Contents

1. [The whole application](#1-the-whole-application)
2. [What every request goes through](#2-what-every-request-goes-through)
3. [Built APIs](#3-built-apis): gateway, auth, users, notification, audit
4. [Planned APIs in release 1](#4-planned-apis-in-release-1)
5. [Planned APIs after release 1](#5-planned-apis-after-release-1)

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

## 3. Built APIs

### auth: proving who you are

| Path (under `/v1`) | Does |
| --- | --- |
| `POST /accounts` | Sign up |
| `POST /email-verification-links`, `POST /email-verifications` | Send a new link, use a link |
| `POST /password-reset-links`, `POST /password-resets` | Send a reset link, set a new password |
| `POST /sessions`, `POST /sessions/two-step` | Sign in, finish with a code |
| `POST /tokens` | Swap a refresh token for a new pair |
| `GET /sessions`, `DELETE /sessions/current`, `DELETE /sessions/{session_id}`, `POST /sessions/others/removals` | List sessions, sign out here, there, or everywhere else |
| `GET /mfa`, `POST /mfa/totp`, `.../confirmations`, `.../removals`, `POST /mfa/backup-codes` | Two-step sign-in settings |
| `GET /me/roles`, `PUT /sessions/current/tenant` | The account switcher |
| `GET /jwks` | Public keys that check access tokens |
| `POST /internal/service-tokens` | For services only: a one-minute token, for the service's own secret |
| `GET /internal/accounts/{account_id}/email-address` | For `notification` only: the address to write to |

#### Sign up and verify the email

```mermaid
sequenceDiagram
  participant C as Client
  participant A as auth
  participant N as notification
  participant Q as RabbitMQ
  participant U as users
  C->>A: POST /v1/accounts (email, password)
  alt Email or password not acceptable
    A-->>C: Refused, with the reason
  else Accepted
    A-->>C: Same answer whether or not the address has an account
  end
  opt Address is new
    A->>A: Save the account and the event together
    A-)U: auth.account.registered.v1
    U->>U: Create the person
    A-)N: Verify-email message with the link
    N->>Q: email.send.requested.v1 (urgent)
  end
  opt Address already has an account
    A-)N: Tell its owner someone tried
    N->>Q: email.send.requested.v1 (urgent)
  end
  C->>A: POST /v1/email-verifications (token from the link)
  A->>A: Mark the email verified
```

- A link lasts 24 hours and works once. A newer link replaces it.
- The message with the link goes by a direct call, never through Kafka (ADR 0022).
- The queue is the end of the line today: `email` is not built, so nothing reaches a real mailbox yet.

#### Sign in

```mermaid
sequenceDiagram
  participant C as Client
  participant A as auth
  participant N as notification
  C->>A: POST /v1/sessions (email, password)
  alt Address is locked
    A-->>C: SIGN_IN_LOCKED
  else Wrong email or password
    A->>A: Count the failure, lock after 10 in 15 minutes
    A-->>C: SIGN_IN_FAILED
  else Account is suspended
    A-->>C: ACCOUNT_SUSPENDED
  else Two-step sign-in is on
    A-->>C: A challenge, valid for 5 minutes
    C->>A: POST /v1/sessions/two-step (challenge, app or backup code)
    A-->>C: Access token and refresh token
  else Password is enough
    A-->>C: Access token and refresh token
  end
  A-)N: auth.session.started.v1
  N->>N: Add a "new sign-in" message to the inbox
  N->>A: Ask for a service token, then the address
  N->>N: Queue the email, if the address is verified
```

- A lock lasts 15 minutes, and the account's owner is told by email.
- Five wrong codes end the challenge, and the password is needed again.
- The event is sent only when a session starts.
- If `auth` or the queue is down, `notification` tries the event again until the email is queued.

#### Stay signed in, and sign out

```mermaid
flowchart TD
  call[Client calls an API] --> ok{Access token<br/>under 10 minutes old?}
  ok -->|Yes| done[Request goes ahead]
  ok -->|No| swap[POST /v1/tokens with the refresh token]
  swap --> check{Refresh token}
  check -->|Good| pair[New access and refresh tokens<br/>the old refresh token stops working]
  pair --> done
  check -->|Used before| stolen[Someone has a copy<br/>the session ends]
  check -->|Session ended, 30 days idle<br/>or 90 days old| again[Sign in again]
  stolen --> again
```

Signing out stops the refresh token at once. An access token already given out works until it expires, at most 10 minutes.

#### Reset a password

1. `POST /v1/password-reset-links` gives the same answer for every address. If there is an account that is not suspended, `auth` asks `notification` to send a link.
2. `POST /v1/password-resets` checks the new password first, so a refused password leaves the link working. The link lasts 30 minutes and works once.
3. `auth` saves the password, ends every session, records `auth.password.reset` for `audit`, and sends a "password changed" message.
4. Two-step sign-in stays on. A reset proves the mailbox, not the authenticator app.

#### Turn on two-step sign-in

1. `POST /v1/mfa/totp` gives a secret for the authenticator app, shown once.
2. `POST /v1/mfa/totp/confirmations` with a first code turns it on and gives the backup codes, shown once.
3. Turning it off or replacing the backup codes needs a code, so a stolen session alone cannot do it.
4. Each change is recorded for `audit`.

#### Switch role

```mermaid
sequenceDiagram
  participant C as Client
  participant A as auth
  participant D as audit
  C->>A: GET /v1/me/roles
  A-->>C: Tenants and the roles held in each
  C->>A: PUT /v1/sessions/current/tenant
  alt No role there
    A-->>C: NO_ROLE_IN_TENANT
  else Session did not pass two-step sign-in
    A-->>C: TWO_STEP_REQUIRED
  else Allowed
    A-)D: auth.staff.signed-in
    A-->>C: New access token for that one tenant
  end
```

`auth` keeps its own copy of roles from `users.role.granted.v1` and `users.role.revoked.v1`. `users` does not publish those yet (slice 2), so the switcher has nobody to switch today.

### users: who you are

| Path (under `/v1`) | Does |
| --- | --- |
| `GET /me`, `PATCH /me` | Read and change the profile |
| `GET /me/preferences`, `PATCH /me/preferences` | Settings that follow the person to every device |
| `GET`, `POST`, `DELETE /me/deletion` | See, ask for and cancel account deletion |

The person is created from `auth.account.registered.v1`. If someone calls `/me` before the event arrives, the person is created then, and the late event changes nothing. The email address is kept only in `auth` (ADR 0023).

#### Delete an account

```mermaid
sequenceDiagram
  participant C as Client
  participant U as users
  participant A as auth
  participant N as notification
  participant D as audit
  C->>U: POST /v1/me/deletion
  U->>U: Start a 30-day wait
  U-)D: users.account.deletion-requested
  U-->>C: 202, with the dates
  Note over C,U: The account still works during the wait
  alt Person changes their mind
    C->>U: DELETE /v1/me/deletion
    U->>U: Put the account back as it was
    U-)D: users.account.deletion-cancelled
  else 30 days pass
    U->>U: Hourly sweep erases the profile
    U-)D: users.account.erased
    U-)A: users.account.deleted.v1
    A->>A: Erase credentials, sessions and roles
    U-)N: users.account.deleted.v1
    N->>N: Erase inbox, preferences and devices
  end
```

Every later service that holds personal data listens to the same event.

### notification: who is told, and how

| Path (under `/v1`) | Does |
| --- | --- |
| `GET /inbox`, `PATCH /inbox/{id}`, `POST /inbox/reads` | List messages, mark one or many read |
| `GET /preferences`, `PATCH /preferences` | Push and email choices, quiet hours |
| `GET /devices`, `PUT /devices/{id}`, `DELETE /devices/{id}` | Phones and tablets that get push |
| `POST /internal/account-messages` | For `auth` only: messages that carry a secret link |

```mermaid
flowchart TD
  ev[Event from Kafka] --> seen{Seen this event before?}
  seen -->|Yes| skip[Do nothing]
  seen -->|No| box[Add to the in-app inbox<br/>always]
  auth[Direct call from auth<br/>with a service token] --> urgent[(Urgent email queue)]
  box -.-> req{Required message?}
  req -.->|Yes| send[Email and push]
  req -.->|No| pref{Channel turned on?}
  pref -.->|No| stop[Inbox only]
  pref -.->|Yes| quiet{Quiet hours?}
  quiet -.->|Push during quiet hours| hold[Hold until they end]
  quiet -.->|Otherwise| send

  classDef planned stroke-dasharray: 5 5
  class req,send,pref,stop,quiet,hold planned
```

- Solid parts work today. The preference and quiet-hour rules are written and tested, but no message uses them until slice 5 adds push.
- The "new sign-in" message goes to the inbox, and by email to a verified address. `notification` asks `auth` for the address each time and never stores it (ADR 0023).
- Inbox messages are kept 90 days, and devices 270 days after the app last registered (both proposed).

**Devices.** The app registers after sign-in and at each start, and removes itself at sign-out. A device belongs to whoever registered last, so a shared phone stops getting the previous person's messages.

### audit: the record of sensitive actions

| Path (under `/v1`) | Does |
| --- | --- |
| `GET /audit-events` | List records, newest first, for staff with the `audit.read` role |

```mermaid
sequenceDiagram
  participant S as Any service
  participant K as Kafka
  participant D as audit
  participant P as Platform staff
  S->>S: Do the action and write the event, in one transaction
  S-)K: audit.action.recorded.v1
  K-)D: Deliver
  alt Event breaks a rule
    D->>D: Skip it and count it for an alert
  else Valid
    D->>D: Add a record, never changed or deleted
  end
  P->>D: GET /v1/audit-events
  D-->>P: A page of records
```

Records hold IDs and codes only. A free-text reason stays in the service that owns it.

## 4. Planned APIs in release 1

Everything in this section is **planned**. Each part gives the resources the service will own, all under `/v1`.

### library: libraries and schools (slice 2)

Resources: `tenants`, `applications`, `branches`, `plans`, `loan-rules`, `staff-invitations`.

```mermaid
sequenceDiagram
  participant O as Owner
  participant L as library
  participant F as files
  participant P as Platform staff
  participant N as notification
  participant U as users
  participant A as auth
  O->>F: Upload registration documents
  O->>L: Register (name, branches, location)
  P->>L: Approve, reject with a reason, or ask for more
  L-)N: library.application.decided.v1
  O->>L: Set branches and loan rules
  O->>L: Invite a librarian
  L-)N: Send the invitation
  Note over U: The librarian accepts after signing in or up
  U-)A: users.role.granted.v1
  A->>A: The librarian can now switch to this library
```

Approval and the library's plan are separate statuses. A lapsed plan gets 14 days of grace, then no new loans, sales or members.

### files: uploads and downloads (slice 2, more in 6)

Resources: `uploads`, `files`, `links`, `lcp-licences`.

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

### books: the catalogue (slice 3, more in 6, 8, 9, 11)

Resources: `books`, `formats`, `contributors`, `rights`, `submissions`, `reviews`, `imports`.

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

- A librarian adds books by ISBN look-up, by hand, or by importing a CSV or MARC file. A Rust worker runs the import and reports each row.
- Each change publishes `books.book.published.v1`, `withdrawn.v1` or `hidden.v1` for `search`, `store` and `borrow`.
- Withdrawing stops new loans and sales. Existing ones continue.

### search: finding a book (slice 3)

Resources: `search`, `suggest`. No account is needed.

1. `search` listens to `books.*`, `library.*` and `borrow.copy.availability-changed.v1`, and its Rust worker updates the index.
2. `GET /v1/search` groups results by ISBN and shows which libraries have the book, by format.
3. Availability is a hint. `borrow` checks again before a reservation.

### membership: joining a library (slice 4, paid plans in 7)

Resources: `membership-plans`, `memberships`, `cards`.

```mermaid
flowchart TD
  near[Find libraries nearby<br/>library] --> plan[Choose a plan<br/>membership]
  plan --> free{Free?}
  free -->|Yes| active[Membership active]
  free -->|No| pending[Membership pending] --> pay[Checkout<br/>store and payments]
  pay -->|payments.payment.succeeded.v1| active
  active --> ev[membership.started.v1]
  ev --> welcome[Welcome message<br/>notification]
  active --> card[Card with a scannable code]
  active --> cancel[Cancel any time<br/>access lasts to the end of the period]
```

### borrow: lending and access (slices 3, 5, 6 and more)

Resources: `copies`, `reservations`, `loans`, `renewals`, `fines`, `access`, `licences`, `queues`.

#### A printed book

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

The database allows only one active loan per copy, even with two desks scanning at once. When the desk is offline, lending is paused.

#### A digital book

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

### reading: where you are in a book (slice 6)

Resources: `progress`, `sessions` (this name clashes with `auth`: open question 27).

1. The app sends progress at most every 30 seconds, and on close.
2. On another device, the reader is asked "Continue from page 112?" when the two disagree.
3. A downloaded book works offline for 30 days, then needs a licence check.
4. Each day, `reading.daily.completed.v1` goes to `analytics` and `classroom`. Finishing a book sends `reading.book.finished.v1`.

### notes: highlights, notes and bookmarks (slice 6)

Resources: `notes`, `highlights`, `bookmarks`, `exports` (clashes with `users`: open question 27).

1. A note is saved on the device first, tied to its place in the book, and synced when online.
2. Notes are private and stay after the loan or licence ends.
3. An export carries citations in APA or MLA.
4. `users.account.deleted.v1` erases them.

### store, inventory, payments, ledger and invoice: money (slice 7)

| Service | Resources |
| --- | --- |
| `store` | `baskets`, `checkouts`, `orders`, `refunds`, `splits` |
| `inventory` | `stock`, `holds` |
| `payments` | `charges`, `subscriptions`, `payouts`, `webhooks` |
| `ledger` | `entries`, `balances` (internal) |
| `invoice` | `invoices` |

#### Checkout

```mermaid
sequenceDiagram
  participant B as Buyer
  participant S as store
  participant I as inventory
  participant P as payments
  participant V as Payment provider
  participant L as ledger
  participant N as invoice
  participant W as borrow
  B->>S: Check out a basket, from one or more sellers
  S->>I: Hold printed stock for 15 minutes
  S->>S: One pending order per seller
  S->>P: One charge for the total
  B->>V: Pay on the provider's page
  V->>P: Signed webhook
  alt Paid
    P-)S: payments.payment.succeeded.v1
    P-)L: Record the entries
    P-)N: Issue the receipts
    S->>S: Mark the orders paid
    S-)W: store.order.completed.v1, so e-books open
    S-)I: store.order.completed.v1, so holds become sales
  else Payment failed or the hold expired
    S->>S: Cancel the orders
    S->>I: Release the stock
  end
```

The provider's webhook decides what is paid, never the buyer's browser. Every step can run twice without changing the result.

#### Refund

1. The reader asks. `store` checks the rule for digital books: within 7 days, and less than 10% read, which it asks `reading`.
2. `payments` refunds through the provider and publishes `payments.payment.refunded.v1`.
3. `store` marks the order refunded, `borrow` removes access, `ledger` reverses the entries, and `invoice` records it.

#### Payout

1. Earnings are held until the refund window ends, then become ready.
2. Each week, ready balances above the minimum are sent to the seller's checked bank account.
3. `payments.payout.sent.v1` or `failed.v1` reaches `ledger` and `notification`.

### authors: becoming an author (slice 8)

Resources: `authors`, `identity-checks`, `claims`, `pen-names`.

```mermaid
flowchart LR
  join[Verify email and phone,<br/>turn on two-step sign-in] --> id[ID and selfie<br/>before the first book]
  id -->|authors.identity.verified.v1| six[Publish in six steps<br/>books and files]
  id -->|authors.identity.failed.v1| retry[Told why by notification]
  six --> review{Staff review}
  review -->|Changes needed| six
  review -->|Approved| live[Listed in search and store]
  live --> sell[Sales and licences<br/>store]
  sell --> bank[Bank and tax details<br/>before the first payout]
  bank --> paid[Weekly payout<br/>payments]
```

Authors see totals only, never which reader bought or read a book.

### Families, in users (slice 9)

Resources in `users`: `families`, `children`, `consents`.

1. A parent adds a child, gives consent and sets limits: age range, daily goal, and approval before buying.
2. `users.family.changed.v1` tells `borrow`, `classroom` and `notification`.
3. `books` shows the child only books rated for their age.
4. When the child asks to buy, `store` waits for the parent's approval.
5. The parent sees titles, progress and time spent. The child is told, and notes stay private.

### classroom: schools (slice 10)

Resources: `levels`, `classes`, `enrolments`, `imports`, `assignments`, `materials`, `rules`, `transfers`, `reports`, `me/school`. The names `imports` and `reports` clash with `books` and `support`: open question 27.

```mermaid
sequenceDiagram
  participant SA as School admin
  participant C as classroom
  participant N as notification
  participant T as Teacher
  participant S as Student
  participant B as borrow
  participant R as reading
  Note over SA: The school is registered and approved in library
  SA->>C: Import levels, classes and students
  C->>C: Check each row and report errors
  C-)N: Invitations
  S->>C: Accept
  C-)B: classroom.enrolment.activated.v1
  T->>C: Assign a book with a due date
  C-)N: classroom.assignment.created.v1
  N-)S: New assignment
  S->>B: Open the book through the class licence
  S->>R: Read
  R-)C: Reading events
  T->>C: See progress on the books they assigned
```

- Primary pupils sign in through `auth` (`POST /v1/pupil-sessions`) with a school code and a QR card or picture password.
- Graduation publishes `classroom.student.graduated.v1`, and `borrow` ends class access. The account and personal notes stay with the person.

### support: help and moderation (slice 11)

Resources: `tickets`, `reports`, `actions`, `appeals`.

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

Tickets move through: open, assigned, waiting for you, resolved.

### analytics: dashboards (slice 12)

Resources: `dashboards/*`, read only.

1. `analytics` listens to events from the other services. It never reads their databases.
2. A library sees loans, returns, overdue books, reservations, members against its plan, and earnings.
3. An author sees sales, licences and earnings as totals only.

### email: sending (slice 1, next to build)

It has no public API.

```mermaid
flowchart LR
  n[notification] --> u[(Urgent queue)] --> e[email]
  n --> b[(Bulk queue)] --> e
  e --> p[Email provider]
  p -->|Accepted| h[Delivery history]
  p -->|Keeps failing| f[email.delivery.failed<br/>and the dead-letter queue]
```

The job holds the address and sometimes a secret link, so it is never logged or kept after sending.

## 5. Planned APIs after release 1

These flows are outlines. Each batch gets its own slices, and exact paths, when it is planned.

| Service | Batch | Flow |
| --- | --- | --- |
| `chat` | 2 | Person sends a message → a first message from a stranger waits as a request → accepted → conversation. Children cannot message adults outside their family. Each library has a shared inbox |
| `room` | 2 | Someone creates a book club → members join → they discuss by chapter → later chapters stay hidden from people who have not read that far |
| `awards` | 3 | `reading.daily.completed.v1` arrives → goal or streak updates, with one rest day a week → badge, with no money value |
| `marketing` | 3 | Seller creates a promotion or discount code → it shows, labelled "Sponsored" → whoever created the discount pays for it at checkout |
| `integrations` | 4 | A library on Growth or Network makes an API key or webhook → an event happens → a signed delivery is sent → retried on failure → shown in the delivery log |
| `media` | 5 | Audio or video is uploaded through `files` → Rust workers convert it → the app streams it, with captions |
| `video` | 5 | Host starts a call or live event → people join through the media server → it is recorded only if everyone agrees |
| `voice` | 5 | The same for voice calls. It is separate from `video`, so one failing does not stop the other |
| `recommendations` | 6 | Reading and loans build up suggestions from the reader's own libraries → each shows a reason → paid placements are labelled |
| `translations` | 6 | Someone asks for a translation → the rights holder's permission is checked → a worker translates → the result is stored |

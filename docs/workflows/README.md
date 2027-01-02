# API workflows

One file for each API. Each shows every call as its own workflow: what happens, in what order, and where it can be refused. For how the APIs work together, see [APP_FLOW.md](../APP_FLOW.md).

## How to read a workflow

```mermaid
flowchart TD
  a(["Start"]) --> b["A step"] --> c{"A question"}
  c -->|No| d("Stops here, with this answer")
  c -->|Yes| e[/"Event: sent to other services"/] --> f(["The final answer"])
```

- Every call needs a signed-in person unless it says "anyone" or names a service. Without a good token, the answer is 401.
- Every call passes the [gateway](gateway.md) first, except `/v1/internal/...`, which only services can reach.
- **Built** workflows describe the code. **Planned** ones come from the requirements, so their steps, names and refusals can change.
- When a call changes, change its workflow in the same pull request.

## Built

| API | What it does | When | Workflows |
| --- | --- | --- | --- |
| [gateway](gateway.md) | The front door. Every request from a client passes it first | Slices 0 to 2. Envoy configuration, no code | 2 |
| [auth](auth.md) | Proves who a person is: credentials, sessions, tokens and two-step sign-in | Slice 1. Pupil sign-in comes in slice 10 | 23 |
| [users](users.md) | Who a person is: profile, settings, where they work, and account deletion | Slices 1 and 2. Families in slice 9 | 17 |
| [notification](notification.md) | Decides who is told, on which channel and when | Slices 1 and 2. Push comes in slice 5 | 13 |
| [audit](audit.md) | Keeps a record of sensitive actions that nobody can change | Slice 0 | 2 |
| [files](files.md) | Keeps every file, checks it, and gives short-lived links | Slice 2. Protected books in slice 6 | 12 |
| [library](library.md) | Registers libraries and schools, and keeps their branches, staff and plans | Slices 2 and 3. Lapsed plans come with billing | 22 |
| [books](books.md) | Keeps the catalogue: books, formats, rights, approvals and reviews | Slice 3. Imports wait for their worker. More in slices 6, 8, 9 and 11 | 14 |
| [borrow](borrow.md) | Lends printed books and decides who can open a digital one | Slice 3, more in slices 5, 6, 7 and 10 | 14 |

## Planned for release 1

| API | What it does | When | Workflows |
| --- | --- | --- | --- |
| [search](search.md) | Finds books across every library, with no account needed | Slice 3 | 3 |
| [membership](membership.md) | Joins readers to libraries, and gives them a card | Slice 4, paid plans in slice 7 | 5 |
| [reading](reading.md) | Remembers where each reader is in each book | Slice 6 | 4 |
| [notes](notes.md) | Keeps highlights, notes and bookmarks | Slice 6 | 4 |
| [store](store.md) | Sells books and licences, from basket to refund | Slice 7 | 5 |
| [inventory](inventory.md) | Counts printed books for sale at each branch | Slice 7 | 4 |
| [payments](payments.md) | Takes money, gives it back, and pays sellers | Slice 7 | 5 |
| [ledger](ledger.md) | Keeps the permanent record of money, for staff and other services only | Slice 7 | 2 |
| [invoice](invoice.md) | Issues numbered invoices and receipts | Slice 7 | 2 |
| [authors](authors.md) | Checks who authors are, and keeps their profiles and pen names | Slice 8 | 4 |
| [classroom](classroom.md) | Runs classes, assignments and materials for schools | Slice 10 | 8 |
| [support](support.md) | Handles help requests, reports and appeals | Slice 11 | 4 |
| [analytics](analytics.md) | Turns events into dashboards | Slice 12 | 2 |
| [email](email.md) | Sends email and keeps a delivery history | Built (slice 1). No public API | 1 |

## Planned after release 1

These are outlines. Each release gets its own detail when it is planned.

| API | What it does | When | Workflows |
| --- | --- | --- | --- |
| [chat](chat.md) | Private messages and shared library inboxes | Release B2 | 2 |
| [room](room.md) | Book clubs, with discussion by chapter | Release B2 | 2 |
| [awards](awards.md) | Reading goals, streaks and badges | Release B3 | 1 |
| [marketing](marketing.md) | Promotions, paid placements and discounts | Release B3 | 2 |
| [integrations](integrations.md) | Lets a library's own systems connect | Release B4 | 2 |
| [media](media.md) | Converts and streams audio and video | Release B5 | 2 |
| [video](video.md) | Video calls and live events | Release B5 | 1 |
| [voice](voice.md) | Voice calls, separate from video so one can fail without the other | Release B5 | 1 |
| [recommendations](recommendations.md) | Suggests books, and says why | Release B6 | 1 |
| [translations](translations.md) | Translates books, with the owner's permission | Release B6 | 1 |

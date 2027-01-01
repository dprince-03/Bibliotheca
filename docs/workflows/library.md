# library workflow

Registers libraries and schools, and keeps their branches, staff and plans.

**Planned.** Slice 2. Steps, paths and refusals can change when it is built.

## The whole workflow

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

## Contents

- [Register: applications](#register-applications)
- [Decide an application](#decide-an-application)
- [Find nearby libraries: tenants](#find-nearby-libraries-tenants)
- [Manage branches: branches](#manage-branches-branches)
- [Set loan rules: loan-rules](#set-loan-rules-loan-rules)
- [Invite staff: staff-invitations](#invite-staff-staff-invitations)
- [Choose a plan: plans](#choose-a-plan-plans)
- [When a plan lapses](#when-a-plan-lapses)

## Register: `applications`

Started by: a library or school owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Give the name, branches<br/>and location"]
  s0 --> s1
  s2["Upload the registration<br/>documents through files"]
  s1 --> s2
  s3{"Are the details and<br/>documents complete?"}
  s2 --> s3
  r3("Saved as a draft, to finish<br/>later")
  s3 -->|No| r3
  s4["Send it for review"]
  s3 -->|Yes| s4
  s5(["Waiting for platform<br/>staff"])
  s4 --> s5
```

## Decide an application

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Read the details and<br/>documents"]
  s0 --> s1
  s2{"Is something missing?"}
  s1 --> s2
  r2("The owner is asked for more<br/>information")
  s2 -->|Yes| r2
  s3{"Is the library or school<br/>genuine?"}
  s2 -->|No| s3
  r3("Rejected, with a reason")
  s3 -->|No| r3
  s4["Approve it"]
  s3 -->|Yes| s4
  s5[/"Event:<br/>library.application.decided.v1,<br/>for notification and<br/>search"/]
  s4 --> s5
  s6(["The owner is told, and<br/>can choose a plan"])
  s5 --> s6
```

- The decision is recorded in `audit`.

## Find nearby libraries: `tenants`

Started by: anyone.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Take the place to search<br/>around"]
  s0 --> s1
  s2["Find approved libraries<br/>with branches nearby"]
  s1 --> s2
  s3(["A list or map, nearest<br/>first"])
  s2 --> s3
```

## Manage branches: `branches`

Started by: the library's owner or manager.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person manage<br/>this library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Add or change a branch:<br/>name, address, location,<br/>opening hours"]
  s1 -->|Yes| s2
  s3(["Saved"])
  s2 --> s3
```

## Set loan rules: `loan-rules`

Started by: the library's owner or manager.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person manage<br/>this library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Set loan days, number of<br/>books, renewals, days to<br/>collect and fines"]
  s1 -->|Yes| s2
  s3(["Saved. borrow uses them<br/>for new loans"])
  s2 --> s3
```

- Until they are changed: 14 days, 5 books, 2 renewals, 3 days to collect (proposed).

## Invite staff: `staff-invitations`

Started by: the library's owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does this person own this<br/>library?"}
  s0 --> s1
  r1("Refused")
  s1 -->|No| r1
  s2["Choose the person's email<br/>address and role"]
  s1 -->|Yes| s2
  s3["Ask notification to send<br/>the invitation"]
  s2 --> s3
  s4["The person signs in or<br/>signs up, and accepts"]
  s3 --> s4
  s5["users saves the role"]
  s4 --> s5
  s6[/"Event:<br/>users.role.granted.v1,<br/>for auth"/]
  s5 --> s6
  s7(["They can switch to this<br/>library, once two-step<br/>sign-in is on"])
  s6 --> s7
```

## Choose a plan: `plans`

Started by: the library's owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the library approved?"}
  s0 --> s1
  r1("Refused until it is")
  s1 -->|No| r1
  s2["Choose Community,<br/>Starter, Growth or<br/>Network"]
  s1 -->|Yes| s2
  s3{"Is it the free Community<br/>plan?"}
  s2 --> s3
  r3("Active at once, up to 300<br/>active members")
  s3 -->|Yes| r3
  s4["Pay through payments"]
  s3 -->|No| s4
  s5[/"Event:<br/>library.plan.changed.v1"/]
  s4 --> s5
  s6(["The plan is active"])
  s5 --> s6
```

## When a plan lapses

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["A plan payment fails or<br/>ends"]
  s0 --> s1
  s2["Start 14 days of grace"]
  s1 --> s2
  s3{"Paid within 14 days?"}
  s2 --> s3
  r3("The plan is active again")
  s3 -->|Yes| r3
  s4[/"Event:<br/>library.plan.lapsed.v1"/]
  s3 -->|No| s4
  s5(["No new loans, sales or<br/>members. Existing members<br/>are never locked out"])
  s4 --> s5
```

---

[All workflows](README.md) · Service: [`services/library`](../../services/library/README.md) · Contract: [`contracts/openapi/library/v1.yaml`](../../contracts/openapi/library/v1.yaml)

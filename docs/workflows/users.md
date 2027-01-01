# users workflow

Who a person is: profile, settings, where they work, and account deletion.

**Built.** Slices 1 and 2. Families come in slice 9.

## The whole workflow

```mermaid
flowchart LR
  reg([auth.account.registered.v1]) --> person[Person created]
  person --> profile[Change profile<br/>and settings]
  person --> ask[Ask for deletion] --> wait[30-day wait]
  wait -->|Cancel| person
  wait -->|Time is up| erase[Erased] --> tell([users.account.deleted.v1])
```

## Contents

- [See my profile: GET /v1/me](#see-my-profile-get-v1me)
- [Change my profile: PATCH /v1/me](#change-my-profile-patch-v1me)
- [See my settings: GET /v1/me/preferences](#see-my-settings-get-v1mepreferences)
- [Change my settings: PATCH /v1/me/preferences](#change-my-settings-patch-v1mepreferences)
- [Ask for deletion: POST /v1/me/deletion](#ask-for-deletion-post-v1medeletion)
- [See a pending deletion: GET /v1/me/deletion](#see-a-pending-deletion-get-v1medeletion)
- [Cancel a deletion: DELETE /v1/me/deletion](#cancel-a-deletion-delete-v1medeletion)
- [When the 30 days end](#when-the-30-days-end)
- [When someone signs up](#when-someone-signs-up)
- [See who works here: GET /v1/role-grants](#see-who-works-here-get-v1role-grants)
- [Give a role: POST /v1/role-grants](#give-a-role-post-v1role-grants)
- [Take a role away: DELETE /v1/role-grants/{id}](#take-a-role-away-delete-v1role-grantsid)
- [See where I work: GET /v1/me/role-grants](#see-where-i-work-get-v1merole-grants)
- [When library approves an organisation, or someone joins one](#when-library-approves-an-organisation-or-someone-joins-one)
- [When the service starts for the first time](#when-the-service-starts-for-the-first-time)
- [Planned: add a child (slice 9)](#planned-add-a-child-slice-9)
- [Planned: download my data](#planned-download-my-data)

## See my profile: `GET /v1/me`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Create the person if<br/>auth's event has not<br/>arrived yet"]
  s0 --> s1
  s2{"Is the account not<br/>deleted?"}
  s1 --> s2
  r2("404 ACCOUNT_DELETED")
  s2 -->|No| r2
  s3(["200 with the status,<br/>name, language and<br/>country"])
  s2 -->|Yes| s3
```

- There is no email address here. Only `auth` keeps it (ADR 0023).

## Change my profile: `PATCH /v1/me`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a JSON object with<br/>known fields of the right<br/>kind?"}
  s0 --> s1
  r1("400 PATCH_INVALID,<br/>FIELD_UNKNOWN or<br/>FIELD_INVALID")
  s1 -->|No| r1
  s2{"Is the account not<br/>deleted?"}
  s1 -->|Yes| s2
  r2("404 ACCOUNT_DELETED")
  s2 -->|No| r2
  s3{"Are the new values<br/>allowed?"}
  s2 -->|Yes| s3
  r3("400 DISPLAY_NAME_INVALID,<br/>LANGUAGE_INVALID or<br/>COUNTRY_INVALID")
  s3 -->|No| r3
  s4["Save. A field left out is<br/>kept, and null clears it"]
  s3 -->|Yes| s4
  s5(["200 with the changed<br/>profile"])
  s4 --> s5
```

## See my settings: `GET /v1/me/preferences`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the account not<br/>deleted?"}
  s0 --> s1
  r1("404 ACCOUNT_DELETED")
  s1 -->|No| r1
  s2(["200 with low-data mode,<br/>theme, text size, font<br/>and motion"])
  s1 -->|Yes| s2
```

## Change my settings: `PATCH /v1/me/preferences`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a JSON object with<br/>known fields of the right<br/>kind?"}
  s0 --> s1
  r1("400 PATCH_INVALID,<br/>FIELD_UNKNOWN or<br/>FIELD_INVALID")
  s1 -->|No| r1
  s2{"Is the account not<br/>deleted?"}
  s1 -->|Yes| s2
  r2("404 ACCOUNT_DELETED")
  s2 -->|No| r2
  s3{"Does every setting keep a<br/>value?"}
  s2 -->|Yes| s3
  r3("400 PREFERENCE_REQUIRED")
  s3 -->|No| r3
  s4{"Are the values allowed?"}
  s3 -->|Yes| s4
  r4("400 THEME_INVALID or<br/>TEXT_SIZE_INVALID")
  s4 -->|No| r4
  s5["Save"]
  s4 -->|Yes| s5
  s6(["200 with the changed<br/>settings"])
  s5 --> s6
```

## Ask for deletion: `POST /v1/me/deletion`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the account not<br/>deleted?"}
  s0 --> s1
  r1("404 ACCOUNT_DELETED")
  s1 -->|No| r1
  s2{"Is a deletion already<br/>waiting?"}
  s1 -->|Yes| s2
  r2("202 with the same dates")
  s2 -->|Yes| r2
  s3["Start a 30-day wait"]
  s2 -->|No| s3
  s4[/"Event:<br/>audit.action.recorded.v1:<br/>users.account.deletion-requested"/]
  s3 --> s4
  s5(["202 with the request and<br/>erase dates"])
  s4 --> s5
```

- The account still works during the wait, so the person can sign in and cancel.

## See a pending deletion: `GET /v1/me/deletion`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the account not<br/>deleted?"}
  s0 --> s1
  r1("404 ACCOUNT_DELETED")
  s1 -->|No| r1
  s2{"Is a deletion waiting?"}
  s1 -->|Yes| s2
  r2("404 NO_DELETION_PENDING")
  s2 -->|No| r2
  s3(["200 with the dates"])
  s2 -->|Yes| s3
```

## Cancel a deletion: `DELETE /v1/me/deletion`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the account not<br/>deleted?"}
  s0 --> s1
  r1("404 ACCOUNT_DELETED")
  s1 -->|No| r1
  s2{"Is a deletion waiting?"}
  s1 -->|Yes| s2
  r2("404 NO_DELETION_PENDING")
  s2 -->|No| r2
  s3["Put the account back as<br/>it was"]
  s2 -->|Yes| s3
  s4[/"Event:<br/>audit.action.recorded.v1:<br/>users.account.deletion-cancelled"/]
  s3 --> s4
  s5(["204"])
  s4 --> s5
```

## When the 30 days end

Started by: a sweep that runs every hour.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Find accounts whose wait<br/>is over, up to 100 at a<br/>time"]
  s0 --> s1
  s2["Erase the profile and<br/>settings"]
  s1 --> s2
  s3[/"Event:<br/>users.account.deleted.v1,<br/>for every service with<br/>personal data"/]
  s2 --> s3
  s4[/"Event:<br/>audit.action.recorded.v1:<br/>users.account.erased"/]
  s3 --> s4
  s5(["Repeat until none are<br/>left"])
  s4 --> s5
```

## When someone signs up

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>auth.account.registered.v1"]
  s0 --> s1
  s2{"Does the person already<br/>exist?"}
  s1 --> s2
  r2("Nothing changes")
  s2 -->|Yes| r2
  s3["Create the person, with<br/>an empty profile and<br/>default settings"]
  s2 -->|No| s3
  s4(["Done"])
  s3 --> s4
```

## See who works here: `GET /v1/role-grants`

Started by: an owner, manager, school admin or platform staff administrator.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the token switched to<br/>this organisation, with<br/>one of those roles?"}
  s0 --> s1
  r1("403 FORBIDDEN")
  s1 -->|No| r1
  s2(["200 with a page of<br/>people, names and roles"])
  s1 -->|Yes| s2
```

- A person with two roles is listed twice.

## Give a role: `POST /v1/role-grants`

Started by: an owner, school admin or platform staff administrator.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"May they give out roles<br/>here?"}
  s0 --> s1
  r1("403 FORBIDDEN")
  s1 -->|No| r1
  s2{"Is it a role they may<br/>give?"}
  s1 -->|Yes| s2
  r2("400 ROLE_INVALID")
  s2 -->|No| r2
  s3{"Does the person work<br/>here already?"}
  s2 -->|Yes| s3
  r3("404 PERSON_NOT_FOUND")
  s3 -->|No| r3
  s4{"Is the role new to them?"}
  s3 -->|Yes| s4
  r4("409 ROLE_ALREADY_HELD")
  s4 -->|No| r4
  s5["Save the role"]
  s4 -->|Yes| s5
  s6[/"users.role.granted.v1<br/>and<br/>audit.action.recorded.v1"/]
  s5 --> s6
  s7(["201 with the role"])
  s6 --> s7
```

- Someone who does not work here yet is invited instead (`library`), so they can say no.
- Platform staff administrators can give platform roles to any account.
- Nobody can give an owner role yet.

## Take a role away: `DELETE /v1/role-grants/{id}`

Started by: an owner or administrator, or the person themselves.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the role theirs, or<br/>in the organisation they<br/>act for?"}
  s0 --> s1
  r1("404 NOT_FOUND")
  s1 -->|No| r1
  s2{"Is it their own, or do<br/>they run this<br/>organisation?"}
  s1 -->|Yes| s2
  r2("403 FORBIDDEN")
  s2 -->|No| r2
  s3{"Is someone else still in<br/>charge?"}
  s2 -->|Yes| s3
  r3("409 LAST_OWNER")
  s3 -->|No| r3
  s4["End the role, and keep<br/>the row"]
  s3 -->|Yes| s4
  s5["Publish<br/>users.role.revoked.v1<br/>and<br/>audit.action.recorded.v1"]
  s4 --> s5
  s6(["204"])
  s5 --> s6
```

- A token already given keeps the role until it ends, at most 10 minutes.

## See where I work: `GET /v1/me/role-grants`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1(["200 with every role they<br/>hold, and its<br/>organisation"])
  s0 --> s1
```

## When library approves an organisation, or someone joins one

Started by: `library.application.decided.v1` or `library.staff-invitation.accepted.v1`.

```mermaid
flowchart TD
  s0(["Event"])
  s1{"Is the event readable<br/>and new?"}
  s0 --> s1
  r1("Skipped")
  s1 -->|No| r1
  s2{"Approved, or an<br/>invitation to a role<br/>that can be given?"}
  s1 -->|Yes| s2
  r2("Nothing to do")
  s2 -->|No| r2
  s3{"Does the account still<br/>exist?"}
  s2 -->|Yes| s3
  r3("Nothing to do")
  s3 -->|No| r3
  s4["Save the role:<br/>library_owner or<br/>school_admin for an<br/>approval, or the role<br/>they were invited to"]
  s3 -->|Yes| s4
  s5(["Publish<br/>users.role.granted.v1"])
  s4 --> s5
```

- An event can never give a platform role.

## When the service starts for the first time

Started by: the `FIRST_PLATFORM_ADMIN` setting.

```mermaid
flowchart TD
  s0(["Start"])
  s1{"Is there no platform<br/>staff administrator yet?"}
  s0 --> s1
  r1("Ignored")
  s1 -->|No| r1
  s2(["That account becomes the<br/>first one"])
  s1 -->|Yes| s2
```

- They add the others with `POST /v1/role-grants`.

## Planned: add a child (slice 9)

Started by: a parent.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Add the child and record<br/>the parent's consent"]
  s0 --> s1
  s2["Set the limits: age<br/>range, daily goal,<br/>approval before buying or<br/>joining a club"]
  s1 --> s2
  s3[/"Event:<br/>users.family.changed.v1,<br/>for borrow, classroom and<br/>notification"/]
  s2 --> s3
  s4(["The child sees only books<br/>rated for their age"])
  s3 --> s4
```

## Planned: download my data

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Ask for an export"]
  s0 --> s1
  s2["Gather the person's data"]
  s1 --> s2
  s3(["The person downloads it<br/>(ACC-08). How the<br/>services work together is<br/>not decided"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/users`](../../services/users/README.md) · Contract: [`contracts/openapi/users/v1.yaml`](../../contracts/openapi/users/v1.yaml)

# users workflow

Who a person is: profile, settings and account deletion.

**Built.** Slice 1. Roles come in slice 2, families in slice 9.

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
- [Planned: give or take away a role (slice 2)](#planned-give-or-take-away-a-role-slice-2)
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

## Planned: give or take away a role (slice 2)

Started by: a library owner or school admin.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Someone accepts an<br/>invitation, or an owner<br/>changes a role"]
  s0 --> s1
  s2["Save the role for that<br/>person and tenant"]
  s1 --> s2
  s3[/"Event:<br/>users.role.granted.v1 or<br/>users.role.revoked.v1"/]
  s2 --> s3
  s4(["auth updates its copy, so<br/>the switcher shows the<br/>change"])
  s3 --> s4
```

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

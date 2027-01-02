# library workflow

Registers libraries and schools, and keeps their branches, staff and plans.

**Built.** Slice 2. When a plan lapses comes with billing.

## The whole workflow

```mermaid
sequenceDiagram
  participant O as Owner
  participant L as library
  participant P as Platform staff
  participant N as notification
  participant U as users
  participant A as auth
  participant S as New librarian
  O->>L: Register, and send it for review
  P->>L: Approve, reject with a reason, or ask for more
  L-)U: library.application.decided.v1
  U-)A: users.role.granted.v1, so the owner can switch to the library
  O->>L: Set branches, loan rules and the plan
  O->>L: Invite a librarian
  L->>N: Send the link
  S->>L: Accept, after signing in or up
  L-)U: library.staff-invitation.accepted.v1
  U-)A: users.role.granted.v1
```

The parts in `users` and `notification` are built on their own branches in slice 2.

## Contents

- [Start a registration: POST /v1/applications](#start-a-registration-post-v1applications)
- [Save the form: PUT /v1/applications/{id}](#save-the-form-put-v1applicationsid)
- [Send it for review: POST /v1/applications/{id}/submission](#send-it-for-review-post-v1applicationsidsubmission)
- [See my applications: GET /v1/applications](#see-my-applications-get-v1applications)
- [Throw a draft away: DELETE /v1/applications/{id}](#throw-a-draft-away-delete-v1applicationsid)
- [See the queue: GET /v1/applications/queue](#see-the-queue-get-v1applicationsqueue)
- [Take one to review: POST /v1/applications/{id}/review](#take-one-to-review-post-v1applicationsidreview)
- [Decide: POST /v1/applications/{id}/decisions](#decide-post-v1applicationsiddecisions)
- [Find libraries nearby: GET /v1/tenants](#find-libraries-nearby-get-v1tenants)
- [See a library's page: GET /v1/tenants/{id}](#see-a-librarys-page-get-v1tenantsid)
- [Manage branches: /v1/branches](#manage-branches-v1branches)
- [Set loan rules: PUT /v1/loan-rules](#set-loan-rules-put-v1loan-rules)
- [Choose a plan: PUT /v1/plans/current](#choose-a-plan-put-v1planscurrent)
- [Invite staff: POST /v1/staff-invitations](#invite-staff-post-v1staff-invitations)
- [See what an invitation is for: POST /v1/staff-invitations/previews](#see-what-an-invitation-is-for-post-v1staff-invitationspreviews)
- [Accept an invitation: POST /v1/staff-invitations/acceptances](#accept-an-invitation-post-v1staff-invitationsacceptances)
- [Tell another service about an organisation: GET /v1/internal/tenants/{tenantId}](#tell-another-service-about-an-organisation-get-v1internaltenantstenantid)
- [Tell search what changed](#tell-search-what-changed)
- [Say who may open a document: POST /v1/internal/file-access-checks](#say-who-may-open-a-document-post-v1internalfile-access-checks)
- [Delete documents nobody uses](#delete-documents-nobody-uses)
- [When an account is erased](#when-an-account-is-erased)
- [When a plan lapses](#when-a-plan-lapses)

## Start a registration: `POST /v1/applications`

Started by: anyone signed in.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are the fields valid?"}
  s0 --> s1
  r1("400 naming the field,<br/>such as NAME_INVALID")
  s1 -->|No| r1
  s2{"Fewer than 5 undecided<br/>applications?"}
  s1 -->|Yes| s2
  r2("422<br/>TOO_MANY_APPLICATIONS")
  s2 -->|No| r2
  s3(["201 with a draft only<br/>this person sees"])
  s2 -->|Yes| s3
```

- Branches and documents can wait until it is sent.

## Save the form: `PUT /v1/applications/{id}`

Started by: the person who made it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are the fields valid?"}
  s0 --> s1
  r1("400 naming the field,<br/>such as NAME_INVALID")
  s1 -->|No| r1
  s2{"Is it theirs?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3{"Is it a draft, or was<br/>more asked for?"}
  s2 -->|Yes| s3
  r3("409<br/>APPLICATION_NOT_EDITABLE")
  s3 -->|No| r3
  s4{"Is If-Match the version<br/>they read?"}
  s3 -->|Yes| s4
  r4("412, or 428 with no If-<br/>Match")
  s4 -->|No| r4
  s5(["200 with the form, and a<br/>new version"])
  s4 -->|Yes| s5
```

- It replaces every field.

## Send it for review: `POST /v1/applications/{id}/submission`

Started by: the person who made it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it theirs, and still<br/>open to change?"}
  s0 --> s1
  r1("404, or 409<br/>APPLICATION_NOT_EDITABLE")
  s1 -->|No| r1
  s2{"Is their email address<br/>verified?"}
  s1 -->|Yes| s2
  r2("403 EMAIL_NOT_VERIFIED")
  s2 -->|No| r2
  s3{"A branch, an address and<br/>location for each, and a<br/>document?"}
  s2 -->|Yes| s3
  r3("422<br/>APPLICATION_INCOMPLETE")
  s3 -->|No| r3
  s4["Claim each document in<br/>files, as this person"]
  s3 -->|Yes| s4
  s5{"Did files answer?"}
  s4 --> s5
  r5("503<br/>DOCUMENTS_NOT_CHECKED")
  s5 -->|No| r5
  s6{"Did they upload every<br/>one?"}
  s5 -->|Yes| s6
  r6("422 DOCUMENT_NOT_FOUND")
  s6 -->|No| r6
  s7{"Has every one passed its<br/>checks?"}
  s6 -->|Yes| s7
  r7("409 DOCUMENT_NOT_READY")
  s7 -->|No| r7
  s8(["200, waiting for<br/>platform staff"])
  s7 -->|Yes| s8
```

- The same call sends it again after staff asked for more.
- `files` keeps the documents; `library` keeps their IDs. A claimed document stays until `library` deletes it.
- The documents changed on another screen meanwhile: 412.

## See my applications: `GET /v1/applications`

Started by: anyone signed in.

```mermaid
flowchart TD
  s0(["Request"])
  s1(["200 with their own,<br/>newest first"])
  s0 --> s1
```

- `GET /v1/applications/{id}` shows one, with what staff decided and why. Anyone else gets 404.

## Throw a draft away: `DELETE /v1/applications/{id}`

Started by: the person who made it.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it theirs?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2{"Was it never sent?"}
  s1 -->|Yes| s2
  r2("409<br/>APPLICATION_NOT_EDITABLE")
  s2 -->|No| r2
  s3(["204, deleted"])
  s2 -->|Yes| s3
```

## See the queue: `GET /v1/applications/queue`

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token hold<br/>library.review?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2(["200, longest waiting<br/>first"])
  s1 -->|Yes| s2
```

- Without `status`, it shows those waiting or in review. Drafts are never shown.

## Take one to review: `POST /v1/applications/{id}/review`

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token hold<br/>library.review?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it someone else's<br/>application?"}
  s1 -->|Yes| s2
  r2("403 OWN_APPLICATION")
  s2 -->|No| r2
  s3{"Is it waiting for staff?"}
  s2 -->|Yes| s3
  r3("409<br/>APPLICATION_NOT_WAITING")
  s3 -->|No| r3
  s4{"Has nobody else taken<br/>it?"}
  s3 -->|Yes| s4
  r4("409 REVIEW_TAKEN")
  s4 -->|No| r4
  s5(["200, in review"])
  s4 -->|Yes| s5
```

- It tells colleagues that someone is on it. It does not stop them deciding.

## Decide: `POST /v1/applications/{id}/decisions`

Started by: platform staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the token hold<br/>library.review?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"If not approving: a<br/>reason code and a<br/>reason?"}
  s1 -->|Yes| s2
  r2("400")
  s2 -->|No| r2
  s3{"Is it someone else's<br/>application?"}
  s2 -->|Yes| s3
  r3("403 OWN_APPLICATION")
  s3 -->|No| r3
  s4{"Is it waiting for staff?"}
  s3 -->|Yes| s4
  r4("409<br/>APPLICATION_NOT_WAITING")
  s4 -->|No| r4
  s5["Approve it, reject it,<br/>or ask for more"]
  s4 -->|Yes| s5
  s6[/"Events:<br/>library.application.decided.v1,<br/>for notification, search<br/>and users.<br/>audit.action.recorded.v1,<br/>for audit"/]
  s5 --> s6
  s7(["201 with the application"])
  s6 --> s7
```

- The reason in words stays here. Events carry only the reason code.
- On approval, `users` gives the applicant the owner's role (`feat/s2-users`).

## Find libraries nearby: `GET /v1/tenants`

Started by: anyone, no account needed.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the place rounded to<br/>2 decimals?"}
  s0 --> s1
  r1("400 LOCATION_TOO_PRECISE")
  s1 -->|No| r1
  s2["Find approved libraries<br/>with an open branch<br/>within the radius"]
  s1 -->|Yes| s2
  s3(["200, nearest first, each<br/>with its nearest branch"])
  s2 --> s3
```

- 2 decimals is about 1 km, so nobody's exact position reaches an address or a log.
- Schools are never listed.

## See a library's page: `GET /v1/tenants/{id}`

Started by: anyone, no account needed.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"An approved library, or<br/>their own school?"}
  s0 --> s1
  r1("404")
  s1 -->|No| r1
  s2(["200 with its name and<br/>open branches"])
  s1 -->|Yes| s2
```

## Manage branches: `/v1/branches`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is this an owner,<br/>manager or school admin<br/>here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Are the fields valid?"}
  s1 -->|Yes| s2
  r2("400 naming the field,<br/>such as NAME_INVALID")
  s2 -->|No| r2
  s3["Open, change or close a<br/>branch"]
  s2 -->|Yes| s3
  s4(["201, 200 or 204"])
  s3 --> s4
```

- Any staff role can read them.
- A change needs `If-Match`: 412 if someone else changed it first, 428 without it.
- A closed branch keeps its record. The last one cannot be closed: 422 `LAST_BRANCH`. At most 1,000.

## Set loan rules: `PUT /v1/loan-rules`

Started by: the staff.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is this an owner,<br/>manager or school admin<br/>here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Are the fields valid?"}
  s1 -->|Yes| s2
  r2("400 naming the field,<br/>such as NAME_INVALID")
  s2 -->|No| r2
  s3{"Is If-Match the version<br/>they read?"}
  s2 -->|Yes| s3
  r3("412, or 428 with no If-<br/>Match")
  s3 -->|No| r3
  s4[/"Event:<br/>audit.action.recorded.v1,<br/>for audit"/]
  s3 -->|Yes| s4
  s5(["200 with the rules"])
  s4 --> s5
```

- Any staff role can read them with `GET`.
- Until they are changed: 14 days, 5 books, 2 renewals, 3 days to collect (proposed).
- How `borrow` gets them is decided in slice 4.

## Choose a plan: `PUT /v1/plans/current`

Started by: the owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is this the owner or<br/>school admin here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"Is it a library?"}
  s1 -->|Yes| s2
  r2("422 PLAN_NOT_FOR_SCHOOLS")
  s2 -->|No| r2
  s3{"Is it the free Community<br/>plan?"}
  s2 -->|Yes| s3
  r3("422 PLAN_NEEDS_PAYMENT,<br/>until payments are built")
  s3 -->|No| r3
  s4[/"Event:<br/>library.plan.changed.v1"/]
  s3 -->|Yes| s4
  s5(["200, active at once"])
  s4 --> s5
```

- `GET /v1/plans` lists the plans. `GET /v1/plans/current` shows the one in use, or 404 `NO_PLAN`.
- The limit of 300 active members is not checked until `membership` counts them.

## Invite staff: `POST /v1/staff-invitations`

Started by: the owner.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is this the owner or<br/>school admin here?"}
  s0 --> s1
  r1("403")
  s1 -->|No| r1
  s2{"A real address, and a<br/>role for this kind of<br/>organisation?"}
  s1 -->|Yes| s2
  r2("400")
  s2 -->|No| r2
  s3{"Under 100 today, and 5<br/>to this address?"}
  s2 -->|Yes| s3
  r3("429 TOO_MANY_INVITATIONS")
  s3 -->|No| r3
  s4["Replace any open<br/>invitation to the same<br/>address"]
  s3 -->|Yes| s4
  s5["Ask notification to send<br/>the link"]
  s4 --> s5
  s6{"Did notification take<br/>it?"}
  s5 --> s6
  r6("503 INVITATION_NOT_SENT,<br/>and any earlier link<br/>still works")
  s6 -->|No| r6
  s7(["201 with the invitation"])
  s6 -->|Yes| s7
```

- The address is not kept: only a hash, and a hint such as `a•••@example.org`.
- `notification` emails the link. The email names the organisation and the role.
- `GET` lists them, and `DELETE /v1/staff-invitations/{id}` takes one back.

## See what an invitation is for: `POST /v1/staff-invitations/previews`

Started by: anyone signed in, with the link.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the link open: known,<br/>unused and under 7 days<br/>old?"}
  s0 --> s1
  r1("404 INVITATION_NOT_VALID")
  s1 -->|No| r1
  s2(["200 with the<br/>organisation and the<br/>role"])
  s1 -->|Yes| s2
```

- One answer for unknown, used, taken back and expired.

## Accept an invitation: `POST /v1/staff-invitations/acceptances`

Started by: anyone signed in, with the link.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is their email address<br/>verified?"}
  s0 --> s1
  r1("403 EMAIL_NOT_VERIFIED")
  s1 -->|No| r1
  s2{"Is the link open?"}
  s1 -->|Yes| s2
  r2("404 INVITATION_NOT_VALID")
  s2 -->|No| r2
  s3[/"Event: library.staff-<br/>invitation.accepted.v1,<br/>for users, which gives<br/>the role"/]
  s2 -->|Yes| s3
  s4(["200 with the<br/>organisation and the<br/>role"])
  s3 --> s4
```

- Accepting again gives the same answer.
- The organisation appears in `GET /v1/me/roles` once `users` and `auth` have heard.

## Tell another service about an organisation: `GET /v1/internal/tenants/{tenantId}`

Started by: `borrow`, `membership` or `files`. Never a client.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it an allowed<br/>service, with its token?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2{"Is there such an<br/>organisation, and<br/>approved?"}
  s1 -->|Yes| s2
  r2("404")
  s2 -->|No| r2
  s3(["200 with its type, name,<br/>loan rules and plan"])
  s2 -->|Yes| s3
```

- `GET /v1/internal/tenants/{tenantId}/branches/{id}` answers the same way for one open branch.

## Tell search what changed

Started by: an approval, or a change to a branch.

```mermaid
flowchart TD
  s0(["Start"])
  s1[/"Event:<br/>library.tenant.changed.v1,<br/>for search"/]
  s0 --> s1
  s2["search reads the public<br/>page, GET<br/>/v1/tenants/{id}"]
  s1 --> s2
  s3(["The index has it. A page<br/>that is not shown, such<br/>as a school's, is left<br/>out"])
  s2 --> s3
```

## Say who may open a document: `POST /v1/internal/file-access-checks`

Started by: `files`, when someone asks for a download link. Never a client.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the caller files,<br/>with its service token?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2{"Was this document<br/>claimed for an<br/>application?"}
  s1 -->|Yes| s2
  r2("200, allowed: false")
  s2 -->|No| r2
  s3{"Is this the applicant,<br/>or platform staff after<br/>it was sent?"}
  s2 -->|Yes| s3
  r3("200, allowed: false")
  s3 -->|No| r3
  s4(["200, allowed: true"])
  s3 -->|Yes| s4
```

- The organisation's other staff may not open them: they can be a person's identity papers.
- An ID in a draft proves nothing. Only `files` can confirm who uploaded a file, when it is claimed.

## Delete documents nobody uses

Started by: a timer, every minute.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Find documents taken out<br/>of an application, or<br/>whose application is<br/>gone"]
  s0 --> s1
  s2{"Does no other<br/>application use it?"}
  s1 --> s2
  r2("It stays")
  s2 -->|No| r2
  s3{"Did files answer?"}
  s2 -->|Yes| s3
  r3("Try again later, waiting<br/>longer each time")
  s3 -->|No| r3
  s4(["files deletes it, but<br/>only if this person<br/>uploaded it"])
  s3 -->|Yes| s4
```

## When an account is erased

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0([users.account.deleted.v1]) --> s1["Delete what the person<br/>registered and nobody<br/>approved"]
  s1 --> s2(["Done. An approved library<br/>stays: it belongs to the<br/>organisation"])
```

## When a plan lapses

**Planned**, with billing. Started by: Kafka, not a client.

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

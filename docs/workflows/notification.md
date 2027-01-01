# notification workflow

Decides who is told, on which channel and when.

**Built.** Slices 1 and 2. Push comes in slice 5.

## The whole workflow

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

## Contents

- [List messages: GET /v1/inbox](#list-messages-get-v1inbox)
- [Mark one message: PATCH /v1/inbox/{id}](#mark-one-message-patch-v1inboxid)
- [Mark all as read: POST /v1/inbox/reads](#mark-all-as-read-post-v1inboxreads)
- [See message choices: GET /v1/preferences](#see-message-choices-get-v1preferences)
- [Change message choices: PATCH /v1/preferences](#change-message-choices-patch-v1preferences)
- [List my devices: GET /v1/devices](#list-my-devices-get-v1devices)
- [Register a device: PUT /v1/devices/{id}](#register-a-device-put-v1devicesid)
- [Remove a device: DELETE /v1/devices/{id}](#remove-a-device-delete-v1devicesid)
- [Send a secret link: POST /v1/internal/account-messages](#send-a-secret-link-post-v1internalaccount-messages)
- [Send an invitation: POST /v1/internal/invitation-messages](#send-an-invitation-post-v1internalinvitation-messages)
- [When someone signs in](#when-someone-signs-in)
- [When staff decide about a registration](#when-staff-decide-about-a-registration)
- [When an account is deleted](#when-an-account-is-deleted)

## List messages: `GET /v1/inbox`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the page size 1 to 200,<br/>and the cursor readable?"}
  s0 --> s1
  r1("400 VALIDATION_FAILED or<br/>INVALID_CURSOR")
  s1 -->|No| r1
  s2["Find the person's<br/>messages, newest first"]
  s1 -->|Yes| s2
  s3(["200 with a page, the next<br/>cursor and the unread<br/>count"])
  s2 --> s3
```

- A message holds a type and IDs. The client writes the words and opens the right screen.

## Mark one message: `PATCH /v1/inbox/{id}`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the person have this<br/>message?"}
  s0 --> s1
  r1("404 MESSAGE_NOT_FOUND")
  s1 -->|No| r1
  s2["Mark it read or unread"]
  s1 -->|Yes| s2
  s3(["200 with the message"])
  s2 --> s3
```

## Mark all as read: `POST /v1/inbox/reads`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Take the newest message<br/>the person was shown"]
  s0 --> s1
  s2["Mark it and every older<br/>one read"]
  s1 --> s2
  s3(["204"])
  s2 --> s3
```

- A message that arrived since then stays unread.

## See message choices: `GET /v1/preferences`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1(["200 with push, email and<br/>quiet hours. All on, with<br/>no quiet hours, until<br/>changed"])
  s0 --> s1
```

## Change message choices: `PATCH /v1/preferences`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a JSON object with<br/>known fields of the right<br/>kind?"}
  s0 --> s1
  r1("400 PATCH_INVALID,<br/>FIELD_UNKNOWN or<br/>FIELD_INVALID")
  s1 -->|No| r1
  s2{"Are the quiet hours two<br/>different times?"}
  s1 -->|Yes| s2
  r2("400 QUIET_HOURS_INVALID")
  s2 -->|No| r2
  s3{"Is the time zone a real<br/>name?"}
  s2 -->|Yes| s3
  r3("400 TIME_ZONE_INVALID")
  s3 -->|No| r3
  s4["Save. Null quiet hours<br/>turns them off"]
  s3 -->|Yes| s4
  s5(["200 with the changed<br/>choices"])
  s4 --> s5
```

- Required messages always go out, whatever is set here.

## List my devices: `GET /v1/devices`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Find the person's phones<br/>and tablets, last seen<br/>first"]
  s0 --> s1
  s2(["200. A push token is<br/>never returned"])
  s1 --> s2
```

## Register a device: `PUT /v1/devices/{id}`

Started by: the app, after sign-in and at each start.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is the platform android or<br/>ios?"}
  s0 --> s1
  r1("400 PLATFORM_UNKNOWN")
  s1 -->|No| r1
  s2["Save the device as this<br/>person's, and nobody<br/>else's"]
  s1 -->|Yes| s2
  s3(["200 with the device"])
  s2 --> s3
```

- On a shared phone, the person before stops getting messages.
- A device not seen for 270 days is removed (proposed).
- A person keeps the 20 devices they used last. Past that, the oldest goes.

## Remove a device: `DELETE /v1/devices/{id}`

Started by: the app, at sign-out.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Does the person have this<br/>device?"}
  s0 --> s1
  r1("404 DEVICE_NOT_FOUND")
  s1 -->|No| r1
  s2["Remove it"]
  s1 -->|Yes| s2
  s3(["204"])
  s2 --> s3
```

## Send a secret link: `POST /v1/internal/account-messages`

Started by: `auth` only (ADR 0022).

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it a service token from<br/>auth, made for<br/>notification?"}
  s0 --> s1
  r1("401")
  s1 -->|No| r1
  s2{"Is it a known message,<br/>with a link only if it<br/>needs one?"}
  s1 -->|Yes| s2
  r2("400 MESSAGE_TYPE_UNKNOWN,<br/>LINK_REQUIRED or<br/>LINK_NOT_ALLOWED")
  s2 -->|No| r2
  s3["Pick the template and<br/>language"]
  s2 -->|Yes| s3
  s4{"Did RabbitMQ take the<br/>urgent email job?"}
  s3 --> s4
  r4("503 QUEUE_UNAVAILABLE")
  s4 -->|No| r4
  s5(["202"])
  s4 -->|Yes| s5
```

## Send an invitation: `POST /v1/internal/invitation-messages`

Started by: `library` only, with a service token.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Is it library's own<br/>service token?"}
  s0 --> s1
  r1("401, or 403 for another<br/>service")
  s1 -->|No| r1
  s2{"A known type and role,<br/>an address, a web link,<br/>and a plain name?"}
  s1 -->|Yes| s2
  r2("400 VALIDATION_FAILED")
  s2 -->|No| r2
  s3["Queue an urgent email"]
  s2 -->|Yes| s3
  s4{"Did the queue take it?"}
  s3 --> s4
  r4("503 QUEUE_UNAVAILABLE")
  s4 -->|No| r4
  s5(["202"])
  s4 -->|Yes| s5
```

- There is no inbox message: the address may have no account.

## When someone signs in

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>auth.session.started.v1"]
  s0 --> s1
  s2["Add #quot;new sign-in#quot; to the<br/>inbox, once per event"]
  s1 --> s2
  s3["Ask auth for the address,<br/>with a service token"]
  s2 --> s3
  s4{"No account, or an address<br/>that is not verified?"}
  s3 --> s4
  r4("Inbox only")
  s4 -->|Yes| r4
  s5["Queue an urgent email"]
  s4 -->|No| s5
  s6(["Done"])
  s5 --> s6
```

- If `auth` or the queue is down, the event is tried again until it works.

## When staff decide about a registration

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>library.application.decided.v1"]
  s0 --> s1
  s2["Add the answer to the<br/>inbox of whoever<br/>registered, once per<br/>event"]
  s1 --> s2
  s3["Ask auth for the<br/>address, with a service<br/>token"]
  s2 --> s3
  s4{"Is the address verified?"}
  s3 --> s4
  r4("Inbox only")
  s4 -->|No| r4
  s5["Queue an urgent email"]
  s4 -->|Yes| s5
  s6(["Done"])
  s5 --> s6
```

- The message says approved, not approved, or more is needed. The reason is read in the app.
- If `auth` or the queue is down, the event is tried again until it works.

## When an account is deleted

Started by: Kafka, not a client.

```mermaid
flowchart TD
  s0(["Start"])
  s1["Receive<br/>users.account.deleted.v1"]
  s0 --> s1
  s2["Erase the person's inbox,<br/>choices and devices"]
  s1 --> s2
  s3(["Done"])
  s2 --> s3
```

---

[All workflows](README.md) · Service: [`services/notification`](../../services/notification/README.md) · Contract: [`contracts/openapi/notification/v1.yaml`](../../contracts/openapi/notification/v1.yaml)

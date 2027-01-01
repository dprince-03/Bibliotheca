# authors workflow

Checks who authors are, and keeps their profiles and pen names.

**Planned.** Slice 8. Steps, paths and refusals can change when it is built.

## The whole workflow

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

## Contents

- [Join as an author: authors](#join-as-an-author-authors)
- [Prove your identity: identity-checks](#prove-your-identity-identity-checks)
- [Use a pen name: pen-names](#use-a-pen-name-pen-names)
- [Claim a profile: claims](#claim-a-profile-claims)

## Join as an author: `authors`

Started by: a signed-in person.

```mermaid
flowchart TD
  s0(["Request"])
  s1{"Are the email, phone and<br/>two-step sign-in set up?"}
  s0 --> s1
  r1("Told what is left to do")
  s1 -->|No| r1
  s2["Make the author account"]
  s1 -->|Yes| s2
  s3(["They can prepare books,<br/>but not publish yet"])
  s2 --> s3
```

## Prove your identity: `identity-checks`

Started by: an author, before the first book.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Send an ID and a selfie<br/>to the checking provider"]
  s0 --> s1
  s2{"Did it pass?"}
  s1 --> s2
  r2("authors.identity.failed.v1,<br/>and the author is told why")
  s2 -->|No| r2
  s3[/"Event:<br/>authors.identity.verified.v1,<br/>for books and<br/>notification"/]
  s2 -->|Yes| s3
  s4(["They can send a book for<br/>approval"])
  s3 --> s4
```

- Only the provider's result is kept, never the ID pictures (proposed).

## Use a pen name: `pen-names`

Started by: an author.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Add a pen name"]
  s0 --> s1
  s2(["Readers see it. Only<br/>platform staff see the<br/>legal name"])
  s1 --> s2
```

## Claim a profile: `claims`

Started by: an author whose books are already listed.

```mermaid
flowchart TD
  s0(["Request"])
  s1["Say which profile is<br/>theirs, with proof"]
  s0 --> s1
  s2{"Do staff agree?"}
  s1 --> s2
  r2("Refused, with a reason")
  s2 -->|No| r2
  s3(["The profile belongs to<br/>the author"])
  s2 -->|Yes| s3
```

---

[All workflows](README.md) · Service: [`services/authors`](../../services/authors/README.md) · Contract: [`contracts/openapi/authors/v1.yaml`](../../contracts/openapi/authors/v1.yaml)

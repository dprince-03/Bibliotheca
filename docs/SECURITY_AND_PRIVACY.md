# Security and privacy

How Bibliotheca protects accounts, data, money and children. Labels: **D** decided, **P** proposed. Compliance with a specific law depends on the launch country (open question 1); this doc is written so that country rules plug in.

## Authentication (`auth`)

| Rule | Label |
| --- | --- |
| Passwords hashed with Argon2id; minimum 10 characters; checked against known breached passwords | P (the breached-password check: D) |
| The breached-password check uses the Have I Been Pwned range API: only the first 5 characters of the password's SHA-1 leave `auth`. If the API is down, sign-up goes on without the check, and the miss is counted | D (2026-12-29; what happens when it is down: P) |
| Two-step sign-in required for library staff, authors, school admins, teachers and platform staff; optional for readers | D (schools P) |
| TOTP authenticator apps with backup codes in R1; passkeys later | P |
| Access tokens: JWT, 10 minutes, signed with keys rotated every 90 days (JWKS endpoint) | P |
| Signing keys and authenticator secrets are stored in `auth`'s database, encrypted with AES-256-GCM under a master key from a Secret (ADR 0021) | D (2026-12-29) |
| Sign-up, verification links and reset links answer the same whether or not the address has an account, and take about as long, so they do not reveal who has one. The owner of a taken address is told by email | P (2026-12-29) |
| Passwords: 10 to 128 characters, counted as people count them, normalised with Unicode NFKC before checking and hashing. No rules about digits or symbols (NIST SP 800-63B). Argon2id with 19 MiB, 2 passes, 1 thread | P (2026-12-29) |
| Emailed links: the token is 32 random bytes, sent after `#` in the link so it never reaches a web server's logs, and stored only as its SHA-256. A verification link works once, for 24 hours; a new one replaces the old | P (2026-12-29) |
| Key rotation: RS256, 2048 bits. A new key is in the key set (`GET /v1/jwks`, cached 5 minutes) a day before it signs, and the old key stays a day after it stops | P (2026-12-29) |
| Refresh tokens: opaque, rotate on every use; reuse of an old one revokes the whole session family | P |
| Web app: tokens stay on its server; the browser holds only a session ID in an `HttpOnly` cookie (ADR 0025) | D (2027-01-01; details P) |
| Sign-in throttling per account and per IP; lockout notices by email | P |
| Throttling in `auth`: 10 failed sign-ins for one address within 15 minutes lock it for 15 minutes, even against the right password. Counted per address whether or not it has an account (stored as a SHA-256 of the address), so a lock shows nothing. The owner gets one notice per lock. The gateway limits each IP address | P (2026-12-29) |
| Two-step sign-in: RFC 6238 codes (SHA-1, 6 digits, 30 seconds, one step of drift either way); no step works twice. Ten backup codes of 10 characters, stored as salted hashes, each working once. After a right password, a challenge lasts 5 minutes and allows 5 wrong codes. Turning it off or replacing backup codes needs a code. Turning it on or off and replacing codes are sent to audit | P (2026-12-29) |
| Password reset: the link lasts 30 minutes and works once; a newer link replaces it. A reset ends every session, removes open two-step challenges, lifts a sign-in lock and tells the owner by email. It does not turn two-step sign-in off, unless nobody had ever verified the address: then someone else may have signed up with it. Sent to audit as `auth.password.reset` | P (2026-12-29) |
| Turning two-step sign-in on asks for the password again, so a stolen access token cannot lock the owner out | D (2027-01-01) |
| "Remember this device": after a right code, signing in there needs only the password for 30 days. A password reset or turning two-step sign-in off forgets every device. People with a role in an organisation always need a code | D (2027-01-01) |
| "Sign out everywhere else" also forgets every remembered device. The device holds a random token and `auth` only its SHA-256. A session that skipped the code does not count as two-step | P (2027-01-01) |
| Ten wrong two-step codes, or wrong passwords when turning it on, within 15 minutes lock them for that account for 15 minutes, across every session and challenge | P (2027-01-01) |
| At most 3 emails of each type (verification, reset, "already registered") to one account in 30 minutes. The last link keeps working | P (2027-01-01) |
| `auth` answers a request for a link first and does the work after, so the time it takes shows nothing | P (2027-01-01) |
| `auth` hashes only as many passwords at once as a quarter of its heap holds; others wait up to a second, then get 503 | P (2027-01-01) |
| Turning two-step sign-in off returns sessions acting for an organisation to reader | P (2027-01-01) |
| Names and addresses with invisible, control or text-turning characters are refused, so one cannot pass for another | P (2027-01-01) |
| A person sees their working sessions with the device name the app gave, and can sign out one or all others (ACC-06). auth keeps no IP address or raw user agent for this | P (2026-12-29) |
| Sessions end after 30 days unused or 90 days in all. Signing out ends the refresh token at once; access tokens already issued last until they expire (at most 10 minutes) | P (2026-12-29) |
| Pupil sign-in: school code plus a signed QR token or picture password; session bound to one device; revocable by the school | D (mechanics P) |
| Staff admin: separate domain, two-step sign-in, IP allowlist or VPN, shorter sessions (8 hours) | D (details P) |

## Authorisation

- **Platform staff** come in through the admin gateway only, from allowed addresses. The public gateway refuses their token (proposed, ADR 0026).
- **Deny by default** in every service; the gateway check is never the only one (P).
- Role-based access per tenant (roles in [DATA_MODEL.md](DATA_MODEL.md), `role_grants`), plus ownership checks on every resource ("is this loan yours, or in your tenant?").
- PostgreSQL row-level security on `tenant_id` as a second line of defence (P).
- Staff tokens are scoped to one tenant at a time; switching tenants issues a new token (P). Switching to a tenant needs a session that passed two-step sign-in, and is sent to audit as `auth.staff.signed-in` (P, 2026-12-29).
- Platform staff decide applications with the `library.review` role (proposed name), and never their own application (P, 2027-01-01).
- Platform staff belong to the platform's own organisation, a fixed tenant ID, so they sign in like other staff: two-step sign-in, and one organisation at a time. A `staff.admin` decides who they are. The first one is named in a setting of `users`, which is ignored once there is one (P, 2027-01-01).
- An organisation always keeps at least one owner: the last one cannot give the role up (P, 2027-01-01).
- Staff invitations: a link that works once, for 7 days, kept only as a hash. At most 100 a day for an organisation and 5 a day to one address. Accepting needs a verified email address, but it need not be the address invited, because `library` does not keep that one (P, 2027-01-01).
- A search for nearby libraries takes a place rounded to 2 decimals, about 1 km. More is refused, so nobody's exact position reaches an address, a cache or a log (P, 2027-01-01).
- Platform staff access by team (verification, moderation, support, finance, growth, system admins) (P).
- Support access to a tenant's data needs approval, lasts a set time, and is logged (P).

## Who sees what (summary)

| Data | Who can see it |
| --- | --- |
| A reader's notes | Only the reader. Never parents, librarians, teachers or staff |
| Reading progress | The reader; parents of children; librarians for their own library's books (readers are told); teachers for books they assigned |
| Purchases | The reader, the seller (order details, not reading), finance staff |
| Which reader bought or read a book | Never the author: authors see totals only (D) |
| Private messages (B2) | The people in the conversation; moderators only when reported (P) |
| Each service's secret (ADR 0024) | That service; `auth` keeps only its hash |
| A person's email address | The person; `auth`, which keeps the only copy, and `notification` when it sends (ADR 0023, D) |
| Identity documents | Verification staff only; we store the provider's result, not the ID images (P) |
| The address a staff invitation goes to | The owner who types it, and `notification` when it sends. `library` keeps only a hash, and a hint such as `a•••@example.org` (P, 2027-01-01) |
| Why an application was rejected, in words | The applicant and platform staff. Events and the audit log carry only a code (D) |
| Library registration documents | Verification staff only; encrypted, malware-scanned (P) |

Full matrix: design doc, Permissions and privacy tab.

## Children and students

| Rule | Label |
| --- | --- |
| Children's accounts are linked to a parent; the parent gives consent | D |
| The age a child's account becomes their own follows their country's law | D |
| Children see only age-appropriate books; no marketing; not in public rankings; never fined | P |
| Children can't message or call adults outside their family (B2) | P |
| Primary pupils' accounts are created by the school from its class list, then linked to a parent | D |
| The school manages the school membership; the account and notes stay with the person (for a child, the parent) | D |
| University parent access is off by default; the school can turn it on; the student must agree | D (agreement P) |
| Teachers see progress only on books they assigned | P |

When a school creates children's accounts, the school may become responsible for consent under local law (for example the Nigeria Data Protection Act 2023, or COPPA and FERPA in the United States). The school agreement must say who is the data controller, and a legal review is a release 1 gate.

## Content protection

| Rule | Label |
| --- | --- |
| Authors choose copy protection; protected books open on up to 5 devices per reader | D |
| Protected books on apps use Readium LCP (production needs an EDRLab certificate) | D (certificate open) |
| No app can print a book or material | D |
| Android: screenshots blocked on protected content (secure window flag) | P |
| iOS and web: screenshots can't be fully blocked; protected school material carries a light watermark with the reader's name | P |
| Downloads are short-lived signed links (5 minutes), issued only after the owning service approves | P |
| Teachers confirm the right to share uploads; takedown through `support` | P |

## Data protection

- TLS 1.2+ for all traffic; HSTS on web domains; mutual TLS between services inside the cluster.
- Encryption at rest for databases, object storage and backups; field-level encryption for MFA secrets and bank details.
- Secrets in a secrets manager; never in Git, images or logs.
- No personal data in logs, traces, metric labels, events or error reports; IDs only.
- Account deletion: 30-day wait, then each service's erasure worker removes personal data; financial records kept without the profile (D). The account works during the wait, so the person can cancel; cancelling restores the status it had, so a suspended account stays suspended. An hourly sweep in `users` erases the profile and publishes `users.account.deleted.v1`; asking, cancelling and erasing are sent to audit (P, 2026-12-29).
- Data export on request (P).
- Data residency: set with the launch country.

## Uploads

- Pre-signed uploads to a quarantine bucket; virus scan, type sniffing (not file extension), size limits, EPUB and PDF checks; only then moved to the main bucket.
- An upload link lasts 15 minutes and works for one type, size and place. A person can start 50 uploads a day (P, 2027-01-01).
- The file is copied out of the link's reach before it is scanned, so it cannot be swapped after the check (P, 2027-01-01).
- A late scan never lets a file through. The scan is asked for again (P, 2027-01-01).
- A download link lasts 5 minutes, and only the owning service decides who gets one. If it does not answer, nobody does. Every link made is in the audit log (P, 2027-01-01).
- Registration documents open only for the person who applied, and for platform staff once the application was sent. Not for the library's other staff (P, 2027-01-01).
- File names are not stored (P, 2027-01-01).
- Files nobody uses, and refused ones, go after 30 days (P, 2027-01-01).
- Images re-encoded to strip metadata.
- Documents are never rendered from user HTML; EPUB content runs in a sandboxed reader.

## Payments

- Card data never touches our systems; the provider's hosted pages or fields collect it.
- Provider webhooks verified by signature and replay window; processed idempotently.
- Two-person approval for large refunds (P); payouts only to verified bank accounts.

## Audit (`audit`)

Append-only records of: sign-ins to staff accounts, role changes, approvals and rejections, refunds, payouts, support access to tenant data, content takedowns, transfers and graduations, data exports and deletions. Each record: who, what, which tenant, when, why, trace ID. Kept 7 years.

- Services send records as `audit.action.recorded.v1` events (decided 2026-12-26; docs/EVENTS_AND_JOBS.md).
- Records hold IDs and codes only: the "why" is a reason code, and free text stays in the owning service (decided 2026-12-26).
- The database refuses updates and truncation, and deletes only records older than 7 years (proposed).
- An account ID in a record is kept for the 7 years even after the account is erased, as a record of what staff did; the record holds no name or contact detail (proposed; confirm with legal advice before launch).
- Reading needs the `audit.read` role (proposed role name).

## Threat model (top risks)

| Threat | Example | Main controls |
| --- | --- | --- |
| Cross-tenant data leak | A librarian reads another library's members | Token tenant scope, service checks, row-level security, tests per endpoint |
| Insecure direct object reference | Changing an ID in a URL to see someone's loan | Ownership checks in every handler; 404 for not-yours |
| Account takeover | Credential stuffing on reader accounts | Breached-password check, throttling, optional two-step sign-in, new-device alerts |
| Child safety | An adult contacting a pupil | No adult–child messages outside family, reporting, moderation |
| Content piracy | Bulk downloading protected books | LCP, device limits, short-lived links, rate limits, watermarking |
| Payment fraud | Stolen cards buying e-books to resell | Provider fraud tools, refund rules, velocity limits |
| Malicious uploads | Malware in a teacher's document | Quarantine, scanning, sandboxed rendering |
| Insider misuse | Staff browsing reader data | Team-scoped access, approval for tenant access, audit log |
| Supply chain | A compromised npm or Maven package | Lockfiles, pinned versions, dependency scanning, signed images |

## Security testing

- Static analysis and dependency scanning on every pull request.
- Dynamic scanning of staging weekly.
- A penetration test before release 1 and yearly after.
- Security review required for changes to `auth`, `payments`, `ledger`, `audit`, `classroom` and children's features.

# Changelog

## 2027-01-02

- `feat/s3-borrow`: printed copies with a barcode, a branch and a status,
  and the count of available copies for `search`. Updated the `borrow`
  contract, `DATA_MODEL.md`, `docs/plan.md`, `docs/BUILD_PLAN.md`, the
  `borrow` workflow, its README and `PERSONAL_DATA.md`. Marked
  `feat/s3-library` merged.
- `feat/s3-library`: `library.tenant.changed.v1` for `search`, and a read of
  an organisation, its loan rules, plan and branches for other services.
  Updated the `library` contract, `EVENTS_AND_JOBS.md`, `SERVICES.md`,
  `docs/plan.md`, `docs/BUILD_PLAN.md` and the `library` workflow. Marked
  `chore/platform-kit` merged.
- `chore/platform-kit`: refusals, text checks, paging, event handling,
  idempotency keys and a test kit move into the platform library, so each
  new service holds only its own rules. `books` uses them. Updated `API.md`,
  `docs/BUILD_PLAN.md` and the platform README. Marked `feat/s3-books`
  merged.
- `feat/s3-books`: catalogues: books, formats, contributors, rights, age
  rating and accessibility, by hand or by ISBN; publishing and withdrawing.
  The books events carry a version. Updated the `books` contract,
  `DATA_MODEL.md`, `EVENTS_AND_JOBS.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, the `books` workflow, its README and
  `PERSONAL_DATA.md`. Marked `feat/s2-gateway` merged.
- `feat/s2-gateway`: the admin gateway, for platform staff only. The audit
  log moved there from the public gateway. Added ADR 0026 (proposed).
  Updated `API.md`, `SECURITY_AND_PRIVACY.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, the `gateway` and `audit` workflows and three
  READMEs. Marked `feat/s2-notification` merged.

## 2027-01-01

- `feat/s2-notification`: messages about a registration, and staff
  invitations by email. `email` can name an organisation and a role in its
  words, and write to an address with no account. Updated the
  `notification` contract, the email job, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, the `notification` and `library` workflows and two
  READMEs. Marked `feat/s2-auth` merged.
- `feat/s2-auth`: `library` and `files` may get service tokens, and a role
  given after its own end is not brought back. Updated `DATA_MODEL.md`,
  `docs/plan.md`, `docs/BUILD_PLAN.md`, the `auth` workflow, its README and
  `PERSONAL_DATA.md`. Marked `feat/s2-users` merged.
- `feat/s2-users`: roles in organisations. `users` gives them when `library`
  approves an organisation or someone accepts an invitation, and owners run
  their team. Platform staff belong to the platform's own organisation. New
  field `grant_id` on the two role events. Updated the `users` contract,
  `DATA_MODEL.md`, `SECURITY_AND_PRIVACY.md`, `EVENTS_AND_JOBS.md`,
  `docs/plan.md`, `docs/BUILD_PLAN.md`, the `users` workflow, its README and
  `PERSONAL_DATA.md`. Marked `feat/s2-library-files` merged.
- `feat/s2-library-files`: `library` claims an application's documents in
  `files`, says who may open them, and deletes those nobody uses. Calling
  another service moved into the `platform` library. Updated the `library`
  contract, `DATA_MODEL.md`, `SECURITY_AND_PRIVACY.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, the `library` and `files` workflows and four
  READMEs. Marked `feat/s2-files` merged.
- `feat/s2-files`: the `files` service. Uploads straight to storage, scan
  jobs and answers, download links, and claims by the owning service. New
  job `files.scan-record.requested.v1`; three new fields on
  `files.scan.requested.v1` and one on `files.file.blocked.v1`. Planned
  `POST /v1/internal/file-access-checks` in `library`. Updated two
  contracts, `EVENTS_AND_JOBS.md`, `DATA_MODEL.md`,
  `SECURITY_AND_PRIVACY.md`, `SERVICES.md`, `APP_FLOW.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, the `files` workflow, its README and
  `PERSONAL_DATA.md`. Marked `feat/s2-library` merged.
- `feat/s2-library`: the `library` service. Registering and deciding,
  libraries nearby, branches, loan rules, the free plan and staff
  invitations. New event `library.staff-invitation.accepted.v1`; two new
  fields on `library.application.decided.v1`. Updated two contracts,
  `EVENTS_AND_JOBS.md`, `DATA_MODEL.md`, `SECURITY_AND_PRIVACY.md`,
  `SERVICES.md`, `API.md`, `docs/plan.md`, `docs/BUILD_PLAN.md`, the
  `library` workflow, its README and `PERSONAL_DATA.md`.
- `feat/s1-remember-device`: "remember this device" in `auth`. Updated the
  contract, `SECURITY_AND_PRIVACY.md`, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `auth` workflow.
- `fix/s1-security-testing`: the slice 1 APIs attacked and the bugs fixed.
  New limits, and 768 MB for each Java service. Updated
  `SECURITY_AND_PRIVACY.md`, `API.md`, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md`, four contracts and the workflows.
- ADR 0025: the web app keeps sign-in tokens on its server (decided by the
  owner). Updated `SECURITY_AND_PRIVACY.md` and `docs/plan.md`.
- "Remember this device" for two-step sign-in, decided by the owner and
  not built yet. Updated `docs/plan.md`.
- `feat/s1-gateway`: the gateway refuses tokens not made for clients.
  Updated `API.md`, `docs/plan.md`, `docs/BUILD_PLAN.md`, the `gateway`
  workflow and its README. Marked `feat/s1-email` merged.
- `feat/s1-email`: the `email` service sends the queued emails, with
  retries, a dead-letter queue, a delivery history and erasure. New event
  `email.delivery.failed.v1`. Updated `EVENTS_AND_JOBS.md`,
  `DATA_MODEL.md`, `docs/plan.md`, `docs/BUILD_PLAN.md`, the dead-letter
  runbook, the `email` workflow, and the `email` README and
  `PERSONAL_DATA.md`. Marked `feat/s1-notification` merged.
- New `docs/workflows/`: one file for each API, with a workflow for every
  call, as the owner asked. `APP_FLOW.md` keeps the whole application and
  links to them.
- `feat/s1-notification`, piece 5: services get tokens from `auth` with
  their own secret (ADR 0024, decided by the owner), and the "new
  sign-in" email. Updated the `auth` contract, `API.md`, `APP_FLOW.md`,
  `SECURITY_AND_PRIVACY.md`, `docs/plan.md`, `docs/BUILD_PLAN.md` and the
  `auth`, `notification` and `platform` READMEs.
- New `docs/APP_FLOW.md`: the flow of the whole application and of each
  API, asked for by the owner. Corrected the sign-in flow in
  `SYSTEM_DESIGN.md` to match the code, and removed a settled path clash
  (`/v1/devices`) from the `gateway` README. Added to `docs/README.md`.
- `feat/s1-notification`, piece 4: push devices. Updated the
  `notification` contract, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `notification` README and
  `PERSONAL_DATA.md`.
- `feat/s1-notification`, piece 3: message preferences and quiet hours.
  Updated the `notification` contract, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `notification` README and
  `PERSONAL_DATA.md`.
- `feat/s1-notification`, piece 2: the inbox, the "new sign-in" message
  and erasure. Updated the `notification` contract, `DATA_MODEL.md`,
  `docs/plan.md`, `docs/BUILD_PLAN.md` and the `notification` README and
  `PERSONAL_DATA.md`.
- `feat/s1-notification`, piece 1: messages from `auth`, queued as urgent
  emails, and service tokens for `/v1/internal/**`. Updated the
  `notification` and `email` contracts, `API.md`, `EVENTS_AND_JOBS.md`,
  `docs/plan.md` (with two open questions), `docs/BUILD_PLAN.md` and the
  `auth`, `platform` and `notification` READMEs.

## 2026-12-29

- `docs/BUILD_PLAN.md`: `feat/s1-users` merged (PR #111); `feat/s1-notification` is next.
- `feat/s1-users`, piece 2: account deletion. Updated the `users`
  contract, `SECURITY_AND_PRIVACY.md`, `DATA_MODEL.md`, `docs/plan.md`
  (with an open question on the erasure job), `docs/BUILD_PLAN.md` and the
  `users` README and `PERSONAL_DATA.md`.
- `feat/s1-users`, piece 1: people, profile and preferences. ADR 0023: a
  person's email address is kept only in `auth` (decided by the owner).
  Updated the `users` contract, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `users` README and `PERSONAL_DATA.md`.
- `docs/BUILD_PLAN.md`: `feat/s1-auth` merged (PR #109); `feat/s1-users` is next.
- Cross-check before the `feat/s1-auth` pull request. The gateway now
  routes `auth`'s paths, and `/v1/devices` goes to `notification`.
  `contractcheck` checks the gateway's routes against the OpenAPI
  contracts. `auth`'s CI also runs on platform and Protobuf changes.
  Updated `SERVICES.md` and `docs/plan.md`.
- `feat/s1-auth`, piece 7: the account switcher, with roles in tokens.
  Updated the `auth` contract, `API.md`, `DATA_MODEL.md`,
  `SECURITY_AND_PRIVACY.md`, `docs/plan.md` (with an open question on
  platform staff roles), `docs/BUILD_PLAN.md` and the `auth` README and
  `PERSONAL_DATA.md`.
- `feat/s1-auth`, piece 6: sessions and devices. Updated the `auth`
  contract, `DATA_MODEL.md`, `SECURITY_AND_PRIVACY.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `auth` README and `PERSONAL_DATA.md`.
  Corrected the requirement for password reset to ACC-05.
- `feat/s1-auth`, piece 5: password reset. Updated the `auth` and
  `notification` contracts, `SECURITY_AND_PRIVACY.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and the `auth` README and `PERSONAL_DATA.md`.
- `feat/s1-auth`, piece 4: two-step sign-in with an authenticator app and
  backup codes. Updated the `auth` contract, `API.md`,
  `SECURITY_AND_PRIVACY.md`, `DATA_MODEL.md`, `docs/plan.md`,
  `docs/BUILD_PLAN.md` and `services/auth/PERSONAL_DATA.md`. Fixed the
  links to `CONTRIBUTING.md`, which moved to the repository root.
- `feat/s1-auth`, piece 3: sign-in, token refresh, sign-out, throttling,
  and suspended and deleted accounts. Added `auth.session.started.v1` to
  the contracts and `docs/EVENTS_AND_JOBS.md`; the paths to the `auth`
  contract; `sign_in_locked` to `notification`'s internal API; updated
  `API.md`, `SECURITY_AND_PRIVACY.md`, `DATA_MODEL.md`, `docs/plan.md`
  (with an open question on lifting a suspension), `docs/BUILD_PLAN.md`
  and `services/auth/PERSONAL_DATA.md`.
- `feat/s1-auth`, piece 2: sign-up and email verification, with the
  breached-password check and a stand-in for `notification`. Wrote ADR 0022
  (secret links by a direct call) and `notification`'s internal API in its
  contract; added the paths to the `auth` contract; updated
  `SECURITY_AND_PRIVACY.md`, `API.md`, `DATA_MODEL.md`, `SERVICES.md`,
  `docs/plan.md` (with an open question on how other services learn the
  email address), `docs/BUILD_PLAN.md`, and `services/auth/PERSONAL_DATA.md`.
- `feat/s1-auth`, piece 1: signing keys, rotation and `GET /v1/jwks`. Wrote
  ADR 0021 (keys and secrets encrypted in `auth`'s database), and recorded
  the owner's slice 1 decisions (decision F, the breached-password check,
  key storage, pushing the branch piece by piece) in `docs/plan.md`,
  `docs/BUILD_PLAN.md`, `docs/SECURITY_AND_PRIVACY.md` and `docs/API.md`.

## 2026-12-28

- Slice 0 is done: marked its branches merged in `docs/BUILD_PLAN.md`, and
  recorded the owner's rule that each pull request is merged before the
  next branch starts. Claude may now merge pull requests
  (`.claude/settings.json`).
- Added the event and job name check (`chore/s0-contracts`):
  `scripts/cmd/contractcheck`, run by `make -C contracts names` and the
  `contracts` workflow. Renamed `push.send.requested.v1` to
  `notification.push.requested.v1`. Wrote the naming rules it checks into
  `docs/EVENTS_AND_JOBS.md` (proposed) and `docs/plan.md`, and updated
  `contracts/README.md`, `scripts/README.md` and `docs/BUILD_PLAN.md`.
- Built the local cluster (`chore/s0-local-platform`): dependencies as plain
  manifests, the collector with Tempo and Grafana, stand-ins for `auth` and
  the rate-limit service, the gateway and `audit` on the shared chart, the
  smoke test and its CI job. Recorded the owner's two choices and the
  proposals in `docs/plan.md`, and updated `docs/OBSERVABILITY.md`,
  `docs/DEPLOYMENT.md`, `docs/BUILD_PLAN.md` and the folder READMEs. The
  collector now removes callers' addresses, user agents and query strings
  from spans, and drops the deprecated batch processor. Fixed the 29 Java
  Dockerfiles, whose OpenTelemetry agent folder could not be read.
- The owner allowed Claude to commit, push, publish branches and open pull
  requests, never as a co-author or contributor. Updated both `CLAUDE.md`
  files.

## 2026-12-26

- Built `audit` (`feat/s0-audit`): the `audit.action.recorded.v1` contract,
  an append-only table, its listener and `GET /v1/audit-events`. Recorded
  the owner's three audit decisions and the proposals in `docs/plan.md`,
  `docs/EVENTS_AND_JOBS.md`, `docs/SECURITY_AND_PRIVACY.md`,
  `docs/SERVICES.md`, `docs/API.md` and `docs/BUILD_PLAN.md`. Fixed the
  platform library's publishing step, which Gradle refused because the
  versions come from the Spring Boot BOM.
- Built the shared Java library `services/platform` (`feat/s0-platform`,
  ADR 0020): UUIDv7 IDs, the caller context, row-level security per
  transaction, problem details, the token check, the outbox and its relay,
  and processed events. Added its CI and release workflow
  (`library-platform.yml`). Updated the row-level security pattern and the
  outbox and inbox tables in `docs/DATA_MODEL.md`, listed the library's
  proposals in `docs/plan.md`, and updated the progress in
  `docs/BUILD_PLAN.md`.

## 2026-12-25

- Added a progress section to `docs/BUILD_PLAN.md`: where the build stands
  and what comes next.
- Built the slice 0 gateway (`feat/s0-gateway`): trace headers and claim
  headers from clients are removed before tracing starts (the scaffold
  removed trace headers too late, so a client could choose the trace);
  verified claims are forwarded; rate limits per account and per IP address
  through Envoy's rate-limit service and Redis, letting requests through
  when it is down; problem details for the gateway's own errors; an access
  log without personal data; Go tests run by `make test` and in CI. Noted in
  `docs/API.md` that gateway errors carry `requestId`, and listed the
  gateway's proposals in `docs/plan.md`.
- Recorded the slice 0 decisions A to E: a shared, versioned Java library
  in `services/platform/` (new ADR 0020, listed in `docs/adr/README.md` and
  `docs/PROJECT_STRUCTURE.md`); the `tenant_id` token claim; `X-RateLimit-*`
  headers; 600 requests a minute per IP address without a token; requests
  let through when the rate-limit service is down. Updated `docs/API.md`,
  `docs/BUILD_PLAN.md` and `docs/plan.md`.
- Added `docs/BUILD_PLAN.md`: what each release 1 slice builds in each
  service, one branch per service per slice, and the decisions needed
  before building. Recorded the owner's decisions (build in slice order;
  one branch per service per slice) in `docs/plan.md` and `docs/ROADMAP.md`,
  and linked the plan from `docs/README.md`.

## 2026-12-24

- Fixed CI for `recommendations` and `translations`: `astral-sh/setup-uv`
  publishes no `v10` major tag, so the Python workflow now pins it to the
  v10.4.2 commit SHA.
- Fixed the four MongoDB services (`chat`, `notes`, `notification`,
  `reading`): Spring Boot 4 renamed `spring.data.mongodb.uri` to
  `spring.mongodb.uri`, so `MONGODB_URI` was ignored. Their health tests now
  connect through `MONGODB_URI`, so a wrong property name fails the test.
  Ignored editor build output (`services/*/bin/`).
- Scaffolded the whole repository as runnable shells: 33 services (29 Java,
  `search` in Rust, two Python, the Envoy `gateway`), four Rust workers,
  five clients plus `clients/shared`, `contracts/`, `deploy/`, `infra/`,
  `scripts/` and CI in `.github/`. Updated the phase and commands in
  `CLAUDE.md` and `.claude/CLAUDE.md`, listed the scaffold's choices as
  proposed in `docs/plan.md`, added open question 27 (resource names claimed
  by two services), added the local files to the service layout in
  `docs/PROJECT_STRUCTURE.md`, and ignored Tauri's generated schemas.
- Brought `docs/plan.md` and `docs/CHANGELOG.md` up to date with their newer
  copies (the 2026-12-14 and 2026-12-20 entries) and removed the copies.
- Removed the duplicate copies of the design brief and the developer docs.
- Fixed links to `CONTRIBUTING.md`, `CHANGELOG.md` and `SECURITY.md` in
  `README.md`, `docs/CONTRIBUTING.md`, `docs/GIT_WORKFLOW.md` and
  `docs/PROJECT_STRUCTURE.md`; both files live in `docs/`.
- Updated `.claude/CLAUDE.md` to match the root `CLAUDE.md`: the topic docs
  are the current state, `plan.md` is the planning log, and the design brief
  is `docs/Bibliotheca design brief.md`.
- Added `scripts/` to the blocked folders listed in the root `CLAUDE.md`.
- Fixed the glossary: "graduated" is an enrolment status in `classroom`, not
  a membership status.
- Updated the token names in `docs/DESIGN_SYSTEM.md` to match the design
  system in `docs/Bibliotheca design system/`.
- The owner removed the per-audience folders under `clients/` and added
  `clients/marketing`, `services/classroom` and `services/integrations`, so
  the skeleton matches `docs/PROJECT_STRUCTURE.md`.
- Updated `.claude/skills/` to the project's stack: rewrote the coding,
  scaffolding, testing, mobile, deployment and design-system skills for Java
  and Spring Boot, JavaScript Next.js, Kotlin Compose Multiplatform, Rust,
  Python and Go scripts on Kubernetes; aligned the database, API, Git and
  debugging skills with `docs/`; added project notes to the general skills
  and a Bibliotheca file to `project-domain-knowledge`. Removed the Go, Gin,
  Express, Node, Nginx, Render and AWS references. Each skill now points to
  the doc that wins over it.
- Rewrote `.gitignore` for the planned stack.
- Decided: Java services build with Gradle and the Kotlin DSL; every client,
  all 33 services, `contracts/`, `deploy/`, `infra/` and `scripts/` are
  scaffolded as runnable shells; `deploy/` and `infra/` stay provider-neutral.
  Recorded in `docs/plan.md`, `docs/PROJECT_STRUCTURE.md` and
  `docs/CODING_STANDARDS.md`.

## 2026-12-20

- Decided: the service fee drops as a library's plan grows (10%, 6%, 4%,
  3%); donations carry no platform fee, with an optional tip; authors'
  e-books open under licence types (one copy, pay per read, whole library,
  class) instead of unlimited access. Recorded in ADR 0019.
- The launch country is still not decided.

## 2026-12-14

- Replaced the 11 audience apps with five: a marketing website, one
  Bibliotheca app on web, desktop and mobile, and a separate internal staff
  admin.
- Recorded four account types (reader, author, library, school); tenants are
  organisations only.
- Added schools as an account type for primary schools, secondary schools
  and universities, shipping in release 1, with classes, assigned reading,
  class materials, class licences, reports, transfers and graduation.
- Recorded the release plan: release 1 core, then community, money and
  growth, library and integrations, rich media, and intelligence batches.
- Proposed a pricing model: free Community plan for libraries, service fee
  by plan, no fee on donations, three e-book licence types plus class
  licences.
- Proposed the `classroom` and `integrations` services.
- Replaced `docs/design-brief/` with the shared design doc, including a
  264-screen inventory that the designer delivers in full.
- Added the developer documentation set in `docs/` and root files
  (`README.md`, `CLAUDE.md`, `CONTRIBUTING.md`, `SECURITY.md`).
- Recorded that MinIO is not used for object storage, because its community
  edition is no longer maintained.

## 2026-12-11

- Added `.claude/CLAUDE.md`, a short project guide for Claude, and
  `.claude/settings.json`, which blocks edits to the code folders during
  planning, blocks staging, committing and destructive Git commands, and
  hides `.env` files.
- Recorded that every API is versioned, and proposed version rules and
  Protobuf with `buf` checks for events and jobs, in `docs/plan.md`.
- Recorded no TypeScript (Next.js apps use JavaScript) and Go for
  `scripts/` in `docs/plan.md`.
- Recorded that services and tooling can use different languages, and
  proposed which heavy workloads become Rust engines, in `docs/plan.md`.
- Recorded that `translations` uses machine learning to translate
  documents, written in Python, in `docs/plan.md`.
- Added `docs/design-brief/`: a design brief for an outside designer (product,
  rules, apps and screens, journeys and statuses, design requirements), plus a
  single PDF, `bibliotheca-design-brief.pdf`. The owner stopped work on the
  HTML mock-ups; a designer will do the design from this brief.
- Recorded author approval, identity checks, public pages and free reads in
  `docs/plan.md`.
- Finished the Group B questions and added Group C proposals in
  `docs/plan.md`.
- Recorded fines, badges and progress visibility, and proposed unlimited
  digital books by default, in `docs/plan.md`.
- Agreed unlimited digital books by default and added Group D proposals in
  `docs/plan.md`.
- Finished the Group D questions and added Group E proposals in
  `docs/plan.md`.
- Recorded the 10% added commission, revenue splits and refunds, and added
  Group F proposals, in `docs/plan.md`.
- Finished the Group E and F questions and added data proposals in
  `docs/plan.md`.
- Recorded the account deletion rule and the proposed book tables in
  `docs/plan.md`.
- Agreed PostgreSQL for `books` and added communication proposals in
  `docs/plan.md`.
- Agreed RabbitMQ and added security and privacy proposals in
  `docs/plan.md`.
- Agreed MFA, copy protection and the `audit` service, added
  `services/audit`, and added client proposals in `docs/plan.md`.
- Added the new `membership`, `search` and `translations` folders to the
  service list in `docs/plan.md`.
- Recorded the 11 client apps, separated by audience, in `docs/plan.md`.
- Added `shared` folders under `clients/web`, `clients/mobile` and
  `clients/desktop`.
- Added `docs/mockups.html`, a temporary mock-up of every screen, and
  `docs/system-map.html`, diagrams of the systems, their communication and
  their states.
- Project owner rejected the first mock-up. It was made without the skills in
  `.claude/skills/`; the redesign must use them.
- Redesigned both pages with glass panels and a modern software-product style.
  They now live in `docs/mock-ups/`.

## 2026-12-10

- Added `docs/plan.md` and recorded the chosen technology stack.
- Recorded the microservices, database-per-service, job queue and S3 storage
  decisions in `docs/plan.md`, with a proposed service map.
- Recorded OpenAPI as the API documentation standard in `docs/plan.md`.
- Recorded OpenTelemetry, the Collector, Tempo and the trace propagation rules
  in `docs/plan.md`.
- Recorded the project structure and its open questions in `docs/plan.md`.
- Renamed the service folders to lowercase and recorded the updated service
  list in `docs/plan.md`: `borrow` replaces lending; `books`, `authors` and
  `gateway` are new.
- Recorded the multi-tenant and author account decisions in `docs/plan.md`.
- Recorded separate library catalogues, library and author selling, and the
  expanded service list in `docs/plan.md`.
- Recorded what `files`, `media`, `room`, `video`, `voice`, `notes` and `awards`
  do in `docs/plan.md`.
- Updated the service list in `docs/plan.md` to match the folders: added
  `audio`, `library` and `voice`, renamed `analysis` to `analytics`, and
  removed `author_auth`.
- Recorded that `video` and `voice` stay separate in `docs/plan.md`.
- Moved `services/audio` into `services/media/audio`, and added
  `services/media/video` and `services/reading`.
- Recorded the planning-first decision and a proposed agenda in `docs/plan.md`.
- Recorded the purpose, user and revenue answers in `docs/plan.md`.
- Recorded the main goal, both office types and both subscription types in
  `docs/plan.md`.
- Recorded the reader, library and author triangle, the priority access
  barriers, cross-library search and the membership share in `docs/plan.md`.
- Recorded how libraries register and readers join, with the Group A
  proposals, in `docs/plan.md`.
- Recorded membership-based pricing, branch coverage and family accounts in
  `docs/plan.md`.
- Finished the Group A questions and added Group B proposals in
  `docs/plan.md`.

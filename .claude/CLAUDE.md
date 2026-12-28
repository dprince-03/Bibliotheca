# Bibliotheca

A multi-tenant platform that brings the library closer to people by
connecting readers, libraries and authors. "Bibliotheca" is a working name.

## Current phase: scaffolded

Since 2026-12-24 every service and client is a runnable shell with no
business logic. The owner lifted the edit block on `services/`, `clients/`,
`contracts/`, `deploy/`, `infra/` and `scripts/`.

- Build features only when the owner asks. The docs still win over the code:
  where a shell and a doc differ, fix the shell.
- Open choices the scaffold made are listed under "Proposed" in the
  "Scaffolding (2026-12-24)" section of `docs/plan.md`.
- Git history before 2026-12-10 is an earlier, different project
  ("Bibliomania", Go). Do not take facts or patterns from it.
- Ignore the mock-ups. `docs/plan.md` still mentions `mock-ups/`; those files
  are gone and are not to be recreated.

## Where things are

| File | Purpose |
|---|---|
| `CLAUDE.md` (repo root) | Rules for every AI agent, and a map of the docs |
| `docs/README.md` | Index of the topic docs: the current state of every area |
| `docs/adr/` | Why each significant decision was made |
| `docs/plan.md` | The planning log: decisions, proposals and open questions in the order they were made |
| `docs/CHANGELOG.md` | One line for every change to the plan or the docs |
| `docs/Bibliotheca design brief.md` | Brief for the outside designer (a copy of the shared design doc linked in `docs/README.md`) |
| `docs/Bibliotheca design system/` | Design tokens and component references |

The topic docs are the current state. Where they and `docs/plan.md` differ,
the topic docs win. Read the relevant topic doc, and the matching section of
`docs/plan.md` for history, before answering a question about the product or
the architecture. Do not rely on memory of earlier sessions.

## Recording decisions

`docs/plan.md` is organised in dated sections. Each section can have three
parts:

- **Decisions (chosen by the project owner)**: only what the owner has
  clearly agreed to.
- **Proposed (not agreed)**: Claude's suggestions and anything not yet
  confirmed.
- **Explicitly open questions**.

Rules:

- Never move a proposal into Decisions until the owner agrees to it.
- When a decision replaces an earlier proposal, remove or update the old
  line, so the plan never contradicts itself.
- When a decision is made, also update the topic doc it affects, and write
  an ADR if it is architectural.
- Every change to the plan or the docs gets one line at the top of today's
  entry in `docs/CHANGELOG.md`.
- If a decision changes something the designer relies on, also update the
  design brief (the shared design doc and `docs/Bibliotheca design brief.md`)
  and say so.

## Firm rules

These are decided. Check the root `CLAUDE.md` and `docs/adr/` for the full
list.

- **No TypeScript anywhere.** Next.js apps are written in JavaScript.
- Languages: Java with Spring Boot for most services, Python for
  `recommendations` and `translations`, Rust for heavy engines, Kotlin for
  mobile, Rust for desktop, Go for `scripts/`.
- Services may use different languages. They share only what is in
  `contracts/`, which must stay language-neutral (OpenAPI, message schemas),
  never code in one language.
- Each service owns its database. No service reads another's database.
- Every API is versioned: REST paths, Kafka events and RabbitMQ jobs.
- Folder names are lowercase.

## Writing style

Match the existing documents:

- Plain, short sentences. Sentence case for headings.
- British spelling (organisation, catalogue, licence).
- Explain a technical term the first time it is used in a document meant for
  the designer.
- No currency symbols: the launch country is not chosen.

## Git

Claude may commit, push, publish branches, open pull requests and merge them
(decided by the owner 2026-12-28). Merge each pull request before starting
the next branch. Never add Claude as a co-author or contributor: no
`Co-Authored-By` trailer, no attribution line in pull requests. No
force-push, hard reset, clean or branch deletion.

## Skills

`.claude/skills/` holds the project's skills. Use them for design, API,
database and documentation work. The owner rejected a mock-up that was made
without them.

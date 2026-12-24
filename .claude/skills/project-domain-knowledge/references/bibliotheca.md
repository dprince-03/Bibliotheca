# Bibliotheca

**Owner:** the project owner (decides everything marked "not decided")
**Status:** planning; no application code yet
**Repo:** this repository. Environments are not set up yet.

This file is a map, not a copy. The rules live in `docs/` and change there; read the doc before relying on anything here.

## 1. Purpose

Bring the library closer to people by connecting readers, authors, libraries and schools, and opening up books people can't easily reach because of distance, rarity, cost or disability. "Bibliotheca" is a working name. → `docs/plan.md` (Purpose, users and revenue)

## 2. Tenants

| Tenant | Owned by service | Notes |
| --- | --- | --- |
| Library (with branches) | `library` | Registers with documents, approved by staff; platform plan by active members |
| School (primary, secondary, university) | `library` (type `school`) + `classroom` | Classes, assigned reading, class licences, transfers, graduation |
| Author organisation | `authors` | Identity check before publishing; sees totals only, never which reader bought or read |

Readers are users, not tenants. One account per person, with roles in many tenants and an account switcher. → ADR 0007, `docs/ARCHITECTURE.md` (Tenancy)

## 3. Roles

Reader, parent and child; author owner and member; library owner, manager and librarian; school admin, school librarian, teacher, student, parent; platform staff by team. → `docs/DATA_MODEL.md` (`role_grants`), `docs/SECURITY_AND_PRIVACY.md` (who sees what)

## 4. Glossary

→ `docs/GLOSSARY.md`. Use its words in code and copy (loan, reservation, copy, licence, enrolment, service fee, free read).

## 5. Core workflows

→ `docs/SYSTEM_DESIGN.md`: sign-in and switching, joining a library, reserving and lending a printed copy, opening a digital book, checkout, publishing, schools, notifications, search indexing, reading sync.

## 6. Business rules that are easy to get wrong

- Prices shown are the full amount the buyer pays, fee included; clients never calculate fees. Fee 10% for authors and Community libraries, 6% / 4% / 3% for Starter / Growth / Network. No fee on donations. → ADR 0019, `docs/PAYMENTS_AND_LEDGER.md`
- Authors' e-books open under licences (one copy, class in R1; pay per read, whole library in B3). A library's own digital books open with no waiting.
- Children are never fined (decided); they see only age-appropriate books and get no marketing (proposed). → `docs/SECURITY_AND_PRIVACY.md`
- A reader's notes are visible only to the reader. Teachers see progress only on books they assigned (proposed).
- Account deletion waits 30 days, then personal data is erased; financial records are kept without the profile.
- No app can print a book.
- The launch country, currency and payment provider are not chosen: store a currency with every amount, no currency symbols in copy (use ¤).

## 7. What is not decided

→ `docs/OPEN_QUESTIONS.md`. Never fill these gaps silently; ask the owner.

# Functional requirements

What the product must do, by area. Each requirement has an ID, the release it ships in, and a label:
**D** decided by the owner, **P** proposed (likely, not final). Screens for each area are listed in the design doc's Screen inventory.

Releases: **R1** core · **B2** community · **B3** money and growth · **B4** library and integrations · **B5** rich media · **B6** intelligence. See [ROADMAP.md](ROADMAP.md).

## 1. Accounts and identity (`auth`, `users`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ACC-01 | A person signs up with email and password, and verifies the email before using paid or social features | R1 | D |
| ACC-02 | One account per person works in every app and every account type | R1 | D |
| ACC-03 | Two-step sign-in is required for librarians, library owners, authors, school admins, teachers and staff; optional for readers | R1 | D (P for school admins, teachers) |
| ACC-04 | Two-step sign-in uses an authenticator app (TOTP) with one-time backup codes; passkeys later | R1 | P |
| ACC-05 | Forgot and reset password by an emailed link that expires after 30 minutes and works once | R1 | P |
| ACC-06 | A person sees and signs out their devices and sessions | R1 | P |
| ACC-07 | Deleting an account waits 30 days and can be cancelled; then personal data is erased and financial records kept as the law requires | R1 | D |
| ACC-08 | A person can download their data | R1 | P |
| ACC-09 | Invitations (library staff, school staff, students, parents) arrive by email and are accepted after sign-in or sign-up | R1 | D |
| ACC-10 | An account switcher moves between the person's roles: reader, author, library staff, school roles | R1 | D |
| ACC-11 | Primary pupils sign in with a school code and a QR card or picture password; no email needed | R1 | D |
| ACC-12 | Accounts have statuses: invited, active, suspended, being deleted, deleted | R1 | D |

**Acceptance:** a person who is a reader, a teacher and a parent signs in once and reaches all three roles from the switcher; a librarian without two-step sign-in set up cannot reach the library account; a deleted account cannot sign in, and its email can be reused after 30 days.

## 2. Libraries (`library`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LIB-01 | A library registers itself: name, branches, location, government registration documents | R1 | D |
| LIB-02 | Staff approve, reject (with a reason) or ask for more information | R1 | D |
| LIB-03 | Approval and the library's plan are separate statuses; a plan is chosen after approval | R1 | P |
| LIB-04 | Plans by active members: Community (free, up to 300), Starter, Growth, Network | R1 | P |
| LIB-05 | Over the member limit: 60 days to move up, then new members wait; existing members are never locked out | R1 | P |
| LIB-06 | A lapsed plan gets a 14-day grace period, then the library is restricted: no new loans, sales or members | R1 | P |
| LIB-07 | Owners manage branches, staff, roles (owner, manager, librarian) and loan rules | R1 | D |
| LIB-08 | Each library sets loan rules; defaults are 14-day loans, 5 books, 2 renewals, 3 days to collect | R1 | D (defaults P) |
| LIB-09 | Custom staff roles on Growth and Network plans | R1 | P |

## 3. Membership (`membership`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| MEM-01 | A reader finds libraries near them on a list or map and joins one or several | R1 | D |
| MEM-02 | Libraries define free and paid plans (monthly, yearly, student); one membership covers every branch | R1 | D |
| MEM-03 | Each library chooses whether to offer a family plan | R1 | D |
| MEM-04 | A member gets a membership card with a scannable code | R1 | D |
| MEM-05 | Statuses: pending, active, payment overdue, suspended, ended | R1 | D |
| MEM-06 | Cancel any time; access lasts to the end of the period; full refund within 48 hours if nothing was borrowed or read | R1 | P |
| MEM-07 | Sponsored memberships: a sponsor pays for a group of readers | B3 | P |

## 4. Books and catalogue (`books`, `inventory`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| BOK-01 | Each library and each author has its own catalogue; libraries do not share catalogues | R1 | D |
| BOK-02 | A book has one or more formats (print, e-book, audiobook, video book); ISBN belongs to a format | R1 | D |
| BOK-03 | Every book carries a rights record, age rating and accessibility details | R1 | P |
| BOK-04 | Librarians add books by ISBN look-up, by hand, or by importing thousands from CSV or MARC | R1 | P |
| BOK-05 | A book has copies per branch; each copy has a barcode and a status | R1 | D |
| BOK-06 | A library uploads its own digital books (rare, local, public domain) | R1 | P |
| BOK-07 | Every author book is approved by staff before it goes on sale | R1 | D |
| BOK-08 | Statuses: draft, in review, changes needed, published, hidden after a complaint, withdrawn | R1 | D |
| BOK-09 | Withdrawing stops new loans and sales; existing loans and purchases continue | R1 | P |
| BOK-10 | Reviews and ratings by readers, moderated | R1 | D |
| BOK-11 | Stock for sale is tracked per branch, and held for 15 minutes at checkout | R1 | P |

## 5. Search and discovery (`search`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| DIS-01 | Anyone, signed in or not, searches every library's public listings at once | R1 | D |
| DIS-02 | Results group by ISBN and show which libraries have the book and its availability per format | R1 | P |
| DIS-03 | Filters: format, subject, language, age rating, availability, free, nearby | R1 | P |
| DIS-04 | Public book, author and library pages are indexable by search engines | R1 | D |
| DIS-05 | Shelves: want to read, reading, finished | R1 | D |
| DIS-06 | Alert me when a wanted book becomes available at a nearby or member library | R1 | D |
| DIS-07 | Recommendations from the reader's own libraries, with a reason; paid placements labelled | B6 | P |

## 6. Print lending (`borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LEN-01 | A member reserves a copy at a chosen branch; reservations are first come, first served | R1 | D (order P) |
| LEN-02 | A ready reservation is collected within the library's window (default 3 days) using a code | R1 | D |
| LEN-03 | At the desk, a librarian scans the card or code, then the book, to lend; scans the book to return | R1 | D |
| LEN-04 | A copy has only one active loan, guaranteed by the database | R1 | P |
| LEN-05 | Renewals are allowed up to the limit unless someone is waiting | R1 | P |
| LEN-06 | Reminders before the due date, on the due date and when overdue | R1 | D |
| LEN-07 | Fines, if the library charges them, are capped at the replacement price and never charged to children | R1 | D (cap P) |
| LEN-08 | The desk works with a USB scanner on desktop and the camera on phones | R1 | D |
| LEN-09 | When the desk is offline, lending is paused and the screen says so | R1 | D |
| LEN-10 | Undo the last desk action within 2 minutes | R1 | P |

## 7. Digital reading (`reading`, `files`, `borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| RD-01 | Members open a library's own digital books with no waiting | R1 | D |
| RD-02 | Authors' books open under the library's or school's licence; one-copy licences use a queue | R1 | D |
| RD-03 | The reader: light, dark, sepia; text size and spacing; dyslexia-friendly font; read-aloud; table of contents; search in book | R1 | D |
| RD-04 | Reading position syncs across devices ("Continue from page 112?") | R1 | P |
| RD-05 | Books download for offline reading and work offline for 30 days before a licence check | R1 | P |
| RD-06 | Authors choose copy protection; protected books open on up to 5 devices per reader | R1 | D |
| RD-07 | No app can print a book | R1 | D |
| RD-08 | Screenshots are blocked where the device allows; protected school material carries a light name watermark | R1 | P |
| RD-09 | Free reads: three opted-in books in one 21-day period per free account | R1 | D |
| RD-10 | Low-data mode: text only, covers off, downloads on Wi-Fi only | R1 | D |
| RD-11 | Dictionary look-up inside the reader | R1 | P |
| RD-12 | Read-aloud uses the device's own text-to-speech in R1; server voices later | R1 | P |
| RD-13 | Audiobook and video book players | B5 | D |

## 8. Notes (`notes`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| NOT-01 | Highlights, notes and bookmarks, linked to their place in the book | R1 | D |
| NOT-02 | Notes are private by default and kept after a loan or licence ends | R1 | P |
| NOT-03 | Notes beside the book on tablets and open folding phones | R1 | D |
| NOT-04 | Export notes with citations (APA, MLA) | R1 | P |
| NOT-05 | Notes work offline and sync when online | R1 | P |
| NOT-06 | Flashcards from highlights | B3 | P |

## 9. Licences (`store`, `borrow`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| LIC-01 | Authors choose which licence types to offer and set prices | R1 | D |
| LIC-02 | One-copy licence: one reader at a time, permanent or 12 or 24 months | R1 | D |
| LIC-03 | Class licence: every student in one class for one term or year | R1 | D |
| LIC-04 | Pay-per-read licence with a monthly cap set by the library | B3 | D |
| LIC-05 | Whole-library licence: unlimited readers for 12 months | B3 | D |
| LIC-06 | Licence statuses: active, ending soon, monthly limit reached, ended | R1 | P |

## 10. Store, checkout and payments (`store`, `payments`, `invoice`, `ledger`)

Money rules in detail: [PAYMENTS_AND_LEDGER.md](PAYMENTS_AND_LEDGER.md).

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| STO-01 | Prices shown are the full amount the buyer pays, including the service fee, from the first time a price appears | R1 | D |
| STO-02 | A basket holds items from several sellers; one payment creates one order per seller | R1 | D |
| STO-03 | E-books open straight after payment; printed books are collected from a branch within 7 days | R1 | D (7 days P) |
| STO-04 | Digital refunds within 7 days if less than 10% read or played | R1 | D |
| STO-05 | Donations to libraries and authors, with no platform fee and an optional tip | R1 | D |
| STO-06 | Invoices and receipts with sequential numbers | R1 | P |
| STO-07 | Seller payouts held until the refund window ends, then weekly | R1 | P |
| STO-08 | Library and author income split by agreement; each order keeps a copy of the split | R1 | D |
| STO-09 | Purchases on mobile hand off to the website until in-app purchase is decided | R1 | P |
| STO-10 | Gifting, pre-orders, discount codes | B3 | P |

## 11. Authors (`authors`, `books`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| AUT-01 | Anyone can join as an author after an identity check | R1 | D |
| AUT-02 | Checks in stages: email, phone and two-step sign-in to join; ID and selfie before the first book; bank and tax details before the first payout | R1 | P |
| AUT-03 | Publish a book in six steps; save and leave at any step | R1 | D |
| AUT-04 | Every book is reviewed by staff; the similar-text check is manual in R1 and automatic in B6 | R1 | D |
| AUT-05 | Pen names; only staff see the legal name | R1 | P |
| AUT-06 | Authors see totals only, never which reader bought or read a book | R1 | D |
| AUT-07 | Claim an existing author profile | R1 | P |
| AUT-08 | Promotions, advance copies, pre-orders, discount codes | B3 | P |

## 12. Schools (`classroom`, `library`, `borrow`, `store`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| SCH-01 | Schools register like libraries, with documents, and are approved by staff | R1 | D |
| SCH-02 | Schools cover primary, secondary and universities | R1 | D |
| SCH-03 | Roles: school admin, school library, teacher, student, parent | R1 | D |
| SCH-04 | The school imports levels, classes and students from a file | R1 | P |
| SCH-05 | Students with email join by invite or by activating a membership the school offers; nobody joins without accepting | R1 | D |
| SCH-06 | Primary pupils' accounts are created by the school; a parent is invited to link | R1 | D |
| SCH-07 | Teachers assign books to a class or student with a due date and optional chapters | R1 | D |
| SCH-08 | Teachers add class materials by subject: documents, e-books, links (video and audio in B5) | R1 | D |
| SCH-09 | Teachers confirm the right to share each upload; staff can take material down | R1 | P |
| SCH-10 | Students request a school library book as a soft copy or a hard copy | R1 | D |
| SCH-11 | Soft copies need digital rights, a class licence, or a public-domain or open licence | R1 | P |
| SCH-12 | Reports: class progress (teacher), school usage (admin), my child (parent) | R1 | D |
| SCH-13 | Teachers see progress only on books they assigned | R1 | P |
| SCH-14 | Parents see assigned books and curriculum; progress for primary and secondary | R1 | D |
| SCH-15 | University parent access is off by default, the school can turn it on, and the student must agree | R1 | D (agreement P) |
| SCH-16 | A school transfers a student's profile to another school on request | R1 | D |
| SCH-17 | Graduated or departed students lose student privileges; the school keeps an attendance record | R1 | D |
| SCH-18 | The account and personal notes stay with the person; for a child, with the parent | R1 | D |
| SCH-19 | School rules: loan rules, age ratings per level, offline downloads, parent access | R1 | D |
| SCH-20 | School plans priced per enrolled student per term or year | R1 | P |

## 13. Families and children (`users`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| FAM-01 | A parent adds a child and gives consent | R1 | D |
| FAM-02 | Parents see titles, progress and time spent; the child is told; notes stay private | R1 | D (telling P) |
| FAM-03 | Limits: age range, daily goal, approval before buying or joining a club | R1 | D |
| FAM-04 | Children see only books rated for their age | R1 | P |
| FAM-05 | Children can't message or call adults outside their family | B2 | P |
| FAM-06 | The age a child's account becomes their own follows their country's law | R1 | D |

## 14. Notifications (`notification`, `email`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| NTF-01 | In-app, push and email channels; the full list is in the design doc's Notifications tab | R1 | D |
| NTF-02 | People set preferences and quiet hours; required messages can't be turned off | R1 | P |
| NTF-03 | Urgent and bulk messages use separate queues | R1 | P |
| NTF-04 | Every notification opens the screen where the person can act | R1 | P |

## 15. Support and moderation (`support`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| SUP-01 | Support tickets with statuses: open, assigned, waiting for you, resolved | R1 | D |
| SUP-02 | Anyone can report a book, review, message, post, profile or teacher material | R1 | P |
| SUP-03 | Staff review, then warn, hide, suspend or ban; one appeal to a different reviewer | R1 | P |
| SUP-04 | Copyright complaints can hide a book while reviewed | R1 | P |
| SUP-05 | Support access to a library's or school's data is approved, time-limited and logged | R1 | P |

## 16. Staff admin (`clients/admin`, many services)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ADM-01 | A separate internal app on its own domain | R1 | D |
| ADM-02 | Queues: library and school applications, author identity checks, book approvals, reports, appeals, tickets | R1 | D |
| ADM-03 | Finance: revenue, payouts, refunds (large ones need a second person), ledger | R1 | D |
| ADM-04 | System: staff and roles by team, rules by country, audit log, system health | R1 | D |
| ADM-05 | Every sensitive action is recorded in `audit` | R1 | D |

## 17. Dashboards and analytics (`analytics`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| ANA-01 | Library dashboard: loans, returns, overdue, reservations, members against plan, earnings | R1 | D |
| ANA-02 | Author overview: earnings held, ready, paid; sales and licences; free reads to purchases | R1 | D |
| ANA-03 | Analytics only listens to events; it never reads other services' databases | R1 | P |
| ANA-04 | Impact reports for grants and sponsors | B4 | D |

## 18. Community (`chat`, `room`) — B2

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| COM-01 | Readers, libraries, authors and schools create book clubs, including private ones | B2 | D |
| COM-02 | Discussion by chapter; later chapters hidden from people who haven't read that far | B2 | P |
| COM-03 | Private messages between readers; a first message from a stranger is a request | B2 | D (request P) |
| COM-04 | A shared inbox per library; authors choose who can message them | B2 | P |

## 19. Money and growth — B3

Badges for daily reading (no money value), reading goals and challenges with one rest day a week, gifting, pre-orders, discount codes paid for by whoever creates them, sponsored memberships, promotions labelled "Sponsored", pay-per-read and whole-library licences.

## 20. Library operations and integrations — B4

Room and computer booking, stocktake by scanning shelves, self-checkout kiosk, impact reports, public API keys, signed webhooks with retries and a delivery log (`integrations`), on Growth and Network plans.

## 21. Rich media — B5

Audiobooks, video books, teachers' video and audio uploads, streaming through `media`, video and voice calls and live events through a media server, recording only with everyone's consent, captions on all of them.

## 22. Intelligence — B6

Recommendations, machine translation with the rights holder's permission, text recognition for scanned rare works, automatic similar-text check on book submission, server-side read-aloud voices.

## 23. Marketing website (`clients/marketing`)

| ID | Requirement | Rel | Label |
| --- | --- | --- | --- |
| WEB-01 | Pages: home, for libraries, for schools, for authors, about, help, contact, privacy, terms | R1 | D |
| WEB-02 | Public book, author and library pages, rendered on the server with structured data | R1 | D |
| WEB-03 | Checkout and membership payment pages for mobile hand-off | R1 | P |
| WEB-04 | Search engine and answer engine optimisation (SEO, AEO) | R1 | D |

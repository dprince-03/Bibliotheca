# Bibliotheca design brief

Dec 11, 2026 · @Prince

## Start here

Bibliotheca connects readers, authors, libraries and schools. This pack holds everything a UI/UX designer needs to design its website and apps. No code has been written yet, so the design comes first. "Bibliotheca" is a working name.

### What we want back first (phase 1)

1. **Visual direction**: one or two options for the overall look, before many screens are designed
2. **Design system**: tokens, type scale, icons and components, in light and dark
3. **14 key screens**, on phone and desktop (listed in the Key screens tab)
4. **Clickable prototypes** of three journeys: a reader joins a library, a reader borrows a printed book, an author publishes a book

Phase 2 is every other screen. Every one of the 264 screens in the Screen inventory tab is part of this job, for every account type, on phone and web, in light and dark, with every state. The key screens are only the first to be reviewed. Phase 2 starts once phase 1 is agreed.

### Reading order

| Tab | What it covers |
| --- | --- |
| 1. The product | What Bibliotheca is, who uses it, the problems it solves |
| 2. Pricing and money | How each side pays, and how prices must be shown |
| 3. Business rules | Rules that change what screens show or allow |
| 4. People | Who the designs are for, what they need, where they work |
| 5. Apps and navigation | The apps, account types, devices and every screen |
| 5a. Schools | Roles, joining, classes, assigned reading, leaving and graduating |
| 6. Key screens | What each of the 14 phase-1 screens must show and do |
| 7. Journeys and statuses | Step-by-step journeys, and every status a screen shows |
| 8. Permissions and privacy | Who can see and do what |
| 9. Notifications | Every message the product sends, and on which channel |
| 10. Content and terms | Voice, words to use, and copy patterns |
| 11. Design requirements | Look, accessibility, themes, states, tokens, technical limits |
| 12. Handoff and acceptance | How to set up Figma, and how we judge a screen done |
| 13. Open questions | What is not decided yet, and who decides |

### Working terms

| Item | Detail |
| --- | --- |
| Project owner | @Prince (Adedayo Adejare) |
| Tool | Figma, with components and variants set up for developers to inspect |
| Launch date | None fixed. Please propose a schedule for phase 1 with your quote |
| Budget | To agree with the designer |
| Reviews | Proposed: one review a week, with comments left in Figma |
| Questions | Ask the owner. Anything marked **not decided** is open to your ideas |

## Apps to design

There are five apps. Everyone except platform staff uses **one Bibliotheca app**, on web, desktop and mobile, and sees the interface for the account type they are using.

| App | Used by | Platform | Built with |
| --- | --- | --- | --- |
| Marketing website | Visitors | Web | Next.js, a separate site |
| Bibliotheca app | All four account types | Web and tablet | Next.js |
| Bibliotheca app | All four account types | Windows, Mac, Linux | Tauri, reusing the web designs |
| Bibliotheca app | All four account types | Android and iOS | Kotlin |
| Staff admin | Platform staff only | Web, internal | A separate internal app |

So you design **two layouts of the Bibliotheca app (web and mobile)**, plus the marketing website and staff admin. Desktop needs only a title bar, an app menu, offline banners and a sign that a USB barcode scanner is ready.

## Four account types

| Account type | What it is | Who works in it |
| --- | --- | --- |
| **Reader** | A person | Readers, parents, children |
| **Author** | An organisation of one or more authors | Authors |
| **Library** | An organisation with branches | Owners, managers, librarians |
| **School** | An organisation with classes | School admins, the school library, teachers, students, parents |

- One sign-in per person. A person can hold several roles at once, such as a reader who is also a teacher and a parent.
- An **account switcher** moves between them. Each account type has its own home, navigation and features; they share one design system.
- Libraries, schools and authors are **organisations**, and their data is kept apart. Readers are people who join them.

**Buying on a phone.** Whether purchases happen inside the mobile app is not decided, because app stores take a share of digital sales. Design phone checkout as a **mobile web page**, with a "Continue on the website" step in the app that hands the reader over and brings them back.

## Decided, proposed and not decided

Every rule in this pack carries one of three labels.

| Label | Meaning | What you do |
| --- | --- | --- |
| **Decided** | Firm. The owner has agreed it | Design to it exactly |
| **Proposed** | Likely but not final | Design to it, and tell us if it causes a problem |
| **Not decided** | Open | Your ideas are welcome. Show options where it changes a screen |

## Release plan

The product ships in batches. Design follows the same order, so phase 1 covers release 1 first.

| Batch | Contents |
| --- | --- |
| **Release 1: Core** | Accounts and two-step sign-in, account switcher, staff admin (verification, book approval, support, basic moderation), libraries and membership, print lending, digital reading, notes and offline, search, reviews and ratings, low-data mode, alerts when a book is available, authors publishing, store and payments, one-copy and class licences, **schools**, families, notifications, accessibility, basic dashboards |
| **Batch 2: Community** | Book clubs, messages, chapter discussions |
| **Batch 3: Money and growth** | Pay-per-read and whole-library licences, sponsored memberships, gifting, pre-orders, discount codes, badges and challenges |
| **Batch 4: Library and integrations** | Room booking, stocktake, self-checkout kiosk, impact reports, public API and webhooks |
| **Batch 5: Rich media** | Audiobooks, video books, teachers' video and audio uploads, calls, live events, captions |
| **Batch 6: Intelligence** | Recommendations, translation, scanning rare works with text recognition, automatic similar-text check |
| **Later** | Referrals, delivery of printed books |

# 1. The product

Bibliotheca brings the library closer to people. It connects readers, authors, libraries and schools with one another, and opens up books people can't easily reach.

## The four account types

Readers are people. Authors, libraries and schools are organisations that readers join or buy from. Each talks to the others.

| Connection | What happens |
| --- | --- |
| Reader and library | Join a library, borrow, reserve, read the library's e-books, ask a librarian |
| Reader and author | Follow, buy, message, join book clubs, attend live readings |
| Library and author | Libraries license authors' e-books; authors hold events at libraries |
| School and student | The school gives students their assigned books and class materials, and lends from its library |
| School and parent | Parents see what their child has been assigned |
| School and author | Schools buy class licences for authors' books |

## Who uses it

| Person | Comes to |
| --- | --- |
| **Reader** | Find, borrow, buy, read and listen; join clubs; earn badges |
| **Parent** | Manage children's accounts; see what they read and what school assigned |
| **Child** | Read and join clubs, with limits set by a parent |
| **Author** | Publish and sell books, license them to libraries and schools, meet readers |
| **Librarian** | Lend and take back books, manage members, answer messages |
| **Library owner** | Register the library, manage branches and staff, see earnings |
| **School admin** | Register the school, set up classes, invite staff and students, buy class licences |
| **Teacher** | Assign reading, add class materials, follow class progress |
| **Student** | Read assigned books and materials, borrow from the school library |
| **Sponsor** (proposed) | Pay for memberships for a group, such as a company or charity |
| **Platform staff** | Approve libraries, schools, authors and books; moderate; support; finance |

Many separate libraries use the platform. Each has its own branches, books, members and staff. A reader can join several libraries at once. One account works in every app, and a person can be both a reader and an author.

## The problems it solves

People can't reach books for four main reasons. The design should help with each.

| Barrier | What helps |
| --- | --- |
| **Distance** | E-books, joining a library in another town, searching every library at once |
| **Rarity** | Libraries can put rare and out-of-print works online |
| **Cost** | Free libraries, free reads, sponsored memberships |
| **Disability** | Screen readers, read-aloud, captions, adjustable text |

The product also supports reading offline and, later, translated books.

## What readers can read

- **E-books, audiobooks and video books**, plus printed books borrowed or bought from a branch
- **A library's own digital books**: works the library owns or holds the rights to, such as rare, local and public-domain works. Members open them with no waiting.
- **Authors' books licensed by a library**: members open them under the licence the library bought. Some licences allow one reader at a time, so readers may join a queue. See the Pricing and money tab.
- **Free reads**: a free account can open three opted-in books within 21 days
- **Bought books**: kept in the reader's library for good

## How it makes money

The full model is in the Pricing and money tab. In short:

- **Library plans**: a free plan for small and free libraries, and paid plans by number of active members
- **Service fee on sales**: added to books, memberships and licences sold on the platform. Paid library plans pay a lower fee.
- **No fee on donations**. Donors can add an optional tip for the platform.

The currency and launch country are **not decided**, so designs must not assume a currency symbol.

# 2. Pricing and money

Libraries join free and pay as they grow, the platform earns a service fee where money changes hands, and nobody is charged twice for the same thing. Everything in this tab is **proposed** unless marked **decided**. Amounts are placeholders until a launch country and currency are chosen.

**Decided on 20 December 2026:** the service fee drops as a library’s plan grows (10%, 6%, 4%, 3%); donations carry no platform fee, with an optional tip; and authors’ e-books open under licence types (one copy, pay per read, whole library, class) instead of unlimited access. Plan prices, member limits and the currency are still not decided.

## Principles

1. **Free to start.** A small or free public library can join and lend at no cost. Libraries bring readers and books, so they must not be priced out.
2. **Charge where value moves.** The platform earns when a book, membership or licence is sold, and through plans for libraries that want more tools.
3. **Never charge twice.** A paid plan lowers the service fee, so a growing library is not billed both ways for the same member.
4. **Nothing on goodwill.** No fee on donations, fines or free memberships.
5. **One honest price.** Readers always see the full price they will pay (decided).

## Who pays whom

| Payer | Pays | For | Platform earns |
| --- | --- | --- | --- |
| Library | Platform | A library plan (Community plan is free) | Plan price |
| Reader | Library | A membership (free or paid) | Service fee on paid memberships |
| Sponsor | Library | Memberships for a group of readers | Service fee, as a membership |
| Reader | Library or author | A book (digital or printed) | Service fee |
| Library | Author | An e-book licence | Service fee |
| Reader | Library or author | A donation | Nothing. Optional tip only |
| Reader | Library | A late fine | Nothing |

## Library plans

A library's plan depends on its **active members**: members, free or paid, who borrowed, read or signed in during the last 30 days. Counting active members only means a library never pays for people who joined once and left.

| Plan | Active members | Branches | Adds | Service fee on the library's sales |
| --- | --- | --- | --- | --- |
| **Community** (free) | Up to 300 | 1 | Catalogue, desk lending, reservations, paid and free memberships, up to 500 of its own digital titles, basic reports | 10% |
| **Starter** | Up to 2,000 | Up to 3 | Licensing authors' e-books, clubs and events, fines, bulk import, unlimited own digital titles | 6% |
| **Growth** | Up to 10,000 | Up to 10 | Video and voice calls, live events with an audience, advanced reports, custom staff roles | 4% |
| **Network** | More than 10,000 | Unlimited | Single sign-on, priority support, a named contact | 3% |

- Plans are paid monthly, or yearly at the price of 10 months.
- Going over a plan's member limit never locks members out. The library gets 60 days to move up a plan, then new members wait until it does.
- Plan prices are **not decided**. Design plan cards with space for a price, a billing period and a yearly saving.

## Service fee on sales

The fee is **added on top of the seller's price and paid by the buyer** (decided). Its rate depends on the seller.

| Seller | Rate |
| --- | --- |
| Author | 10% |
| Library on Community | 10% |
| Library on Starter, Growth or Network | 6%, 4% or 3% |

It applies to books, paid memberships, sponsored memberships and e-book licences. The seller's share covers the payment provider's fee (decided).

| Example | Seller's price | Buyer pays | Seller receives (before payment provider's fee) | Platform earns |
| --- | --- | --- | --- | --- |
| E-book from an author | 1,000 | 1,100 | 1,000 | 100 |
| Monthly membership, library on Starter | 2,000 | 2,120 | 2,000 | 120 |
| E-book licence bought by a library | 30,000 | 33,000 | 30,000 | 3,000 |

The buyer's price is rounded to the currency's smallest unit, and the platform absorbs the rounding.

## Donations

- Readers can donate to libraries and authors (decided).
- **No platform fee.** The recipient gets the full amount, less the payment provider's fee.
- The donor can tick "Cover the payment fee" so the recipient gets every unit.
- The donor can add an **optional tip** for the platform. It starts at zero and is never pre-selected.

## E-book licences (library buys from an author)

A library's members can open an author's book only under a licence the library holds. The author chooses which licence types to offer and sets each price. These types follow the lending models libraries already use with major distributors ([OverDrive lending models](https://developer.overdrive.com/resources/overdrive-information/lending-models)).

| Licence | Readers at once | Lasts | Library pays | Best for |
| --- | --- | --- | --- | --- |
| **One copy** | One. Others join a queue | Permanent, or 12 or 24 months (author's choice) | Once per copy | Most books |
| **Pay per read** | Unlimited | While the library keeps it | Each time a member reads past 10% of the book, up to a monthly limit the library sets | Trying new or niche books |
| **Whole library** | Unlimited | 12 months | One price, set by the library's plan size | Book clubs, school reading, popular titles |

- A library's own digital books (rare, local, public-domain works it holds rights to) need no licence. Members open them with no waiting.
- Authors see totals per library, never which reader read their book (decided).
- A library and an author can split income from copies the library sells, such as 30% and 70% (decided). Each order keeps a copy of the split.

## Readers

- **Free to join.** A free account can search, buy, join free libraries and use three free reads.
- **Free reads** (decided): three books within one 21-day period, from books whose author or library opts in. Authors see how many free reads led to a purchase.
- No paid reader plan at launch.

## Fines

- Each library chooses whether to charge late fines (decided).
- A fine is capped at the book's replacement price, is never charged to children, and carries no platform fee.

## Refunds and cancellations

| Item | Rule |
| --- | --- |
| E-book | Within 7 days, if less than 10% has been read (decided) |
| Audiobook or video book | Within 7 days, if less than 10% has been played |
| Printed book | Refunded automatically if not collected within 7 days |
| Membership | Cancel any time; access lasts to the end of the period. Full refund within 48 hours of the first payment if nothing was borrowed or read |
| E-book licence | Within 7 days, if no member has opened the book |
| Library plan | Cancel any time; the plan lasts to the end of the period |

A refund returns the service fee too.

## Payouts to sellers

- Earnings are **held** until the refund window ends: 7 days for digital sales, or collection for printed books.
- Then they become **ready** and are paid weekly, once above a minimum amount.
- Bank and tax details are needed before the first payout.

## A library's plan lapses

1. Payment fails: the library gets a **14-day grace period** and a warning on every staff screen.
2. After 14 days the library is **restricted**: no new loans, sales or members.
3. Members keep everything they already have: current loans, bought books and access until their membership ends.

## How prices must look

- Show the **full price the buyer pays** from the first time a price appears (decided). Checkout shows "Includes 100 service fee".
- Write **"Free"**, never "0".
- Until the currency is chosen, mock up prices with the generic currency sign **¤** (for example ¤1,100). Leave room for a 3-letter code before or after the amount.
- A basket with several sellers is grouped by seller, each with a subtotal, then one total and one payment. It becomes one order per seller (decided).
- Plan cards show the monthly price, the yearly price and the saving.

# 3. Business rules

These rules change what screens show or allow. Each carries a label: **decided**, **proposed** or **not decided**. Money rules are in the Pricing and money tab.

## Accounts and sign-in

| Rule | Label |
| --- | --- |
| One account works in every app. A person can be a reader, an author and library staff at once, and switches role from the account menu | Decided |
| Two-step sign-in is required for librarians, library owners, authors and staff, and optional for readers | Decided |
| Deleting an account waits 30 days and can be cancelled in that time | Decided |
| Anyone can download their data from settings | Proposed |
| Copy-protected books open on up to 5 devices. Readers see and remove their devices in settings | Decided (5 devices), proposed (device screen) |

## Libraries

| Rule | Label |
| --- | --- |
| A library registers itself with its name, branches, location and government registration documents | Decided |
| Staff approve, reject or ask for more information | Decided |
| Approval and the library's plan are separate statuses. A library chooses a plan after approval | Proposed |
| A reader finds libraries near them on a list or map, and chooses which to join. One membership covers every branch | Decided |
| Each library sets its own loan rules. Defaults: 14-day print loans, 5 books at once, 2 renewals, 3 days to collect a reservation | Decided (own rules), proposed (defaults) |
| Reservations are first come, first served. A book someone is waiting for can't be renewed | Proposed |
| Each library chooses whether to offer a family plan | Decided |
| Documents are private and seen only by the verification team | Proposed |

## Reading and digital books

| Rule | Label |
| --- | --- |
| A library's own digital books open with no waiting | Decided (replaces "unlimited by default") |
| Authors' books open under the library's or school’s licence: one copy, pay per read, whole library or class (decided) | Proposed |
| Reading position, highlights and notes sync across devices | Proposed |
| Downloaded books work offline for 30 days, then the app must go online once to check the licence | Proposed |
| Notes are private by default and kept after a loan ends | Proposed |
| A limited e-book loan ends by itself; there is nothing to return | Proposed |

## Children and families

| Rule | Label |
| --- | --- |
| A child's account is linked to a parent's account | Decided |
| Parents see what their children read: titles, progress and time spent | Decided |
| The child is told that a parent can see this. The child's notes stay private | Proposed |
| Children see only books rated for their age | Proposed |
| Children can't message or call adults outside their family | Proposed |
| A child needs a parent's approval to buy, or to create or join a club | Proposed |
| Children are never charged fines and never appear in public rankings | Proposed |
| The age when a child's account becomes their own follows their country's law | Decided |

## Privacy

| Rule | Label |
| --- | --- |
| Librarians can see members' reading progress | Decided |
| Only for their own library's books, never notes, and readers are told | Proposed |
| Authors see totals only, never which reader bought or read their book | Decided |
| Moderators read private messages only when someone reports them | Proposed |

## Authors

| Rule | Label |
| --- | --- |
| Anyone can join as an author after an identity check | Decided |
| Checks come in stages: email, phone and two-step sign-in to join; ID and selfie before the first book; bank and tax details before the first payout | Proposed |
| Every book is approved by staff before it goes on sale, including a similar-text check | Decided |
| Authors choose whether their books are copy-protected | Decided |
| Authors can use a pen name; only staff see the legal name | Proposed |
| An author profile can exist before the author joins, and be claimed later | Proposed |
| Authors choose who can message them: everyone, followers or nobody | Proposed |

## Community

| Rule | Label |
| --- | --- |
| Readers, libraries and authors can all create book clubs, including private ones | Decided |
| Readers can message each other privately | Decided |
| A first message from a stranger arrives as a request to accept or decline | Proposed |
| Libraries and authors start calls; readers ask for one | Decided |
| Video calls, voice calls and live events with an audience are all needed | Decided |
| Recording a call needs everyone's consent. Calls and events have captions | Proposed (consent), decided (captions) |
| Club discussions are organised by chapter. Comments on later chapters are hidden from people who haven't read that far | Proposed |

## Badges

| Rule | Label |
| --- | --- |
| Readers earn badges for daily reading. Badges have no money value | Decided |
| A daily goal is set by the reader (or by a parent, for a child) | Proposed |
| One rest day a week does not break a reading streak | Proposed |

## Moderation and support

| Rule | Label |
| --- | --- |
| Anyone can report a book, message, club post or profile | Proposed |
| Staff review the report, then warn, hide, suspend or ban | Proposed |
| A copyright complaint can hide a book while it is reviewed | Proposed |
| The person affected gets one appeal, reviewed by a different staff member | Proposed |
| Support's access to a library's data is approved, time-limited and logged | Proposed |
| Large refunds need a second staff member to approve | Proposed |

## Schools

Full detail is in the Schools tab.

| Rule | Label |
| --- | --- |
| Schools cover primary, secondary and universities, and ship in release 1 | Decided |
| Everyone has one account. Students join a school by email invite or by activating a membership the school offers | Decided |
| Primary pupils' accounts are created by the school; pupils sign in with a school code and a QR card or picture password; a parent links the account | Decided |
| The school manages the membership; the account and personal notes stay with the person (for a child, with the parent) | Decided |
| A school can transfer a student's profile to another school on request | Decided |
| Graduated or departed students lose all student privileges; the school keeps a record that they attended | Decided |
| Parents of university students see curriculum and assigned materials only if the school allows it | Decided |
| The student must also agree to parent access at university | Proposed |
| Students request a soft copy or a hard copy of a school library book | Decided |
| Soft copies need digital rights, a class licence, or a public-domain or open licence | Proposed |
| Teachers upload documents, e-books and links in release 1; video and audio in batch 5 | Decided |
| Teachers confirm they have the right to share each upload | Proposed |

## Printing and copying

| Rule | Label |
| --- | --- |
| No app can print a book or material | Decided |
| Screenshots are blocked where the device allows; protected material carries a light watermark with the reader's name | Proposed |

# 4. People

These are working sketches of the people the apps serve, written from the owner's knowledge of the problem. **They are assumptions, not research.** Proposed: before phase 2, talk to at least five people from each audience and update this tab.

## At a glance

| Person | Main device | Where | Time in the app | Design priority |
| --- | --- | --- | --- | --- |
| Reader | Phone (often a low-cost Android), sometimes a laptop | Home, commute, school | Long reading sessions | Calm reading screen, offline, low data |
| Parent | Phone | Home | Short check-ins | See a child's reading at a glance; approve requests fast |
| Child | Shared tablet or a parent's phone | Home, school | Short sessions | Simple, safe, encouraging |
| Author | Laptop, phone for checking | Home office | Bursts: publish, then check sales | Clear publishing steps; honest numbers |
| Librarian | Desktop at a desk with a USB scanner; phone on the floor | Busy front desk | All day | Speed, keyboard and scanner, few clicks |
| Library owner | Laptop | Office | Weekly | Earnings, members and staff in one view |
| Platform staff | Desktop | Office | All day, in queues | Dense queues, clear decisions, audit trail |

## Reader

**Who:** an adult or student who reads for study or pleasure. Lives far from a good library, or can't afford many books.

**Wants to:** find a book fast across every library, read it now, keep notes, and pick up where they left off on another device.

**Frustrations:** slow or costly data, books listed but not available, prices that grow at checkout, small text.

**The design must:** show what is available right now and where; work offline; keep data use low; show the full price first.

## Parent and child

**Who:** a parent managing one to three children's accounts.

**Wants to:** set limits once, approve requests in one tap, and see what each child is reading without spying on private notes.

**The design must:** make each child's reading visible at a glance; show the child plainly what the parent can see; keep the child's app simple and safe.

## Author

**Who:** often self-published, sometimes with a small press. Writes on a laptop and checks sales on a phone.

**Wants to:** publish a book without help, license it to libraries, see what it earns, and meet readers.

**Frustrations:** long approval with no news, unclear fees, payouts that arrive late.

**The design must:** show each publishing step and the review status; show fees and earnings honestly; never show which reader bought a book.

## Librarian

**Who:** works the front desk of a branch, often with a queue of people waiting.

**Wants to:** lend or take back a book in seconds, find a member fast, and know which reservations are ready.

**Frustrations:** too many clicks, pop-ups that interrupt scanning, losing work when the internet drops.

**The design must:** work from the keyboard and a scanner alone; keep the scan field focused; show clearly when the desk is offline and what is paused.

## Library owner

**Who:** runs a private, school, community or public library with one or more branches.

**Wants to:** register quickly, invite staff, set loan rules and membership plans, and see earnings and members over time.

**The design must:** make registration status clear at every step; show the plan, usage and earnings in one place.

## Platform staff

**Who:** verification, moderation, support and finance teams.

**Wants to:** work through queues quickly and make the right decision with the evidence in view.

**The design must:** use dense lists with filters; place documents beside the decision buttons; ask for a reason on every rejection; log every sensitive action.

## Teacher

**Who:** teaches one or more classes, from primary to university. Plans lessons on a laptop, checks the class on a phone.

**Wants to:** assign reading in a minute, share materials with one class, and see who is behind before the lesson.

**The design must:** make assigning reading a few taps; show class progress at a glance; make clear which books the class can open now and which need a licence.

## Student

**Who:** a primary pupil on a shared tablet, a secondary student on a parent's or their own phone, or a university student on a laptop.

**Wants to:** find what is due and open it straight away, without buying or searching.

**The design must:** put "reading due" first; give primary pupils a simpler, larger, picture-led layout; make soft-copy and hard-copy requests obvious.

## School admin

**Who:** an administrator or the head of IT at a school.

**Wants to:** import classes and students once a term, invite staff, buy licences and see usage.

**The design must:** handle large imports with clear error reports; show term set-up as clear steps.

# 5. Apps and navigation

Everyone except platform staff uses one Bibliotheca app on web, desktop and mobile, and sees the interface for the account type they are using: reader, author, library or school. The marketing website and staff admin are separate apps. The navigation groups below are a suggestion; the designer can reorganise them.

## The apps

| App | Platforms | Contains |
| --- | --- | --- |
| Marketing website | Web | Company pages, public book, author and library pages, help |
| Bibliotheca app | Web, desktop (reuses web), Android and iOS | Reader, author, library and school account types |
| Staff admin | Web, internal only | Verification, moderation, support, finance, system |

The marketing website also has public pages for books, authors and libraries, so search engines and AI assistants can find them. Visitors without an account can search and see these pages (decided).

## Devices to design for

| Device | Width to check |
| --- | --- |
| Phone | 360 to 430 px |
| Folding phone, open (such as Samsung Fold) | About 768 px, nearly square |
| Tablet | 768 to 1024 px |
| Desktop and web | 1280 px and wider |

- Readers' notes must work well on tablets and open folding phones, with the book and notes side by side (decided).
- On phones, librarians scan with the camera; at a desk they use a USB barcode scanner.
- On phones, purchases hand off to the mobile website (see Start here).

## Shared by every account type

- **Account menu**: switch role (reader, author, library staff), switch library for staff of several libraries, settings, sign out
- **Notifications**: a bell with a list; see the Notifications tab
- **Search**: in every app, scoped to that app's needs
- **Help**: link to the help centre and a support ticket form

## Marketing website

- **Company**: home, for libraries (with plans and prices), for authors, about
- **Public pages**: search results, book page, author page, library page
- **Help**: help centre, help article, contact, privacy and terms
- **Account**: sign up (reader, library or author), sign in
- **Buying on mobile**: checkout and membership payment pages that the mobile apps hand off to

## Reader account

- **Start**: sign in, two-step code, choose favourite subjects
- **Home**: home, notifications
- **Discover**: search, libraries near me (list and map), book, author, library, join a library (choose a plan), basket, checkout, receipt, donate (with optional tip)
- **My books**: loans, reservations (with a code to show at the desk), queue for one-copy e-books, purchases, downloads for offline reading, notes, edit a note
- **Reading**: e-book reader, audiobook player, video book player
- **Community**: book clubs, a club, create a club, messages, message request, video call, voice call, live event
- **Profile**: memberships (with a scannable membership card), badges, family, a child's reading, devices, settings, support tickets

## Library account

- **Start**: sign in, register a library (step by step, with document upload), application status, choose a plan
- **Today**: dashboard, reports
- **Desk**: lend and return (scan a card, then a book), loans, reservations, orders to collect
- **Catalogue**: books, add a book (by ISBN or by hand), import thousands of books from a file, a book and its copies, stock for sale, own digital books, licences from authors (browse, buy, renew)
- **Members**: members, a member, membership plans, sponsored groups
- **Inbox**: shared messages, clubs and events, announcements, calls
- **Money**: earnings, agreements with authors, fines, discounts, payouts, the library's own plan and usage
- **Manage**: branches, staff and roles, loan rules, settings

## Author account

- **Start**: sign in, identity check
- **Overview**: earnings, sales, things waiting
- **Books**: my books, publish a book (step by step), review status, a book's statistics, licence types and prices
- **Readers**: messages, clubs, live events, hosting a live event, calls, promotions
- **Earnings**: sales, licences sold to libraries, payouts, agreements with libraries, donations
- **Profile**: public profile, pen name, settings

## School account

Details are in the Schools tab. Each role sees its own navigation.

- **School admin**: dashboard, register the school (with documents), classes and levels, import students, staff and invitations, rules, class licences, reports, transfers, the school's plan
- **School library**: the library account's Desk and Catalogue, plus soft-copy and hard-copy requests
- **Teacher**: my classes, a class, assign reading, class materials (add, edit), class progress
- **Student**: My school (reading due, materials by subject), school library, request a soft or hard copy, my history at the school
- **Parent**: my children, a child's assigned reading and curriculum

## Staff admin (separate internal app)

- **Start**: sign in
- **Overview**: dashboard, analytics
- **Verification**: library applications, review a library's documents, author identity checks, book approvals, review a book (including a similar-text check)
- **Moderation**: reports, review a report, appeals
- **Support**: tickets, a ticket, find a person, temporary access to a library
- **Finance**: revenue, payouts, refunds (large ones need a second person), ledger, library plans
- **Growth**: campaigns, website and help articles
- **System**: staff and roles, rules by country, audit log, system health, settings

## Also needed in every app

- Forgot password and reset password
- Verify email address
- Set up two-step sign-in
- Delete my account, including the 30-day wait and cancelling it
- Download my data
- Free reads: what's included and days left
- A parent adding a child, and giving consent
- An author claiming an existing author profile
- Inviting library staff and accepting an invitation
- "Continue on the website" hand-off from the mobile apps
- Error pages: page not found, no permission, service unavailable

# 5a. Schools

A school puts every assigned book and class material in one app, so students don't have to hunt through bookshops and libraries. Teachers assign reading, and parents see what was assigned. Schools ship in release 1 and cover primary schools, secondary schools and universities (decided).

## Roles

| Role | Does |
| --- | --- |
| **School admin** | Registers the school, imports classes and students, invites staff, sets rules, buys class licences, sees reports, handles transfers |
| **School library** | Runs the school's library: catalogue, lending, reservations, soft-copy requests |
| **Teacher** | Runs their classes, assigns reading with due dates, adds class materials, sees class progress |
| **Student** | Reads assigned books and class materials, borrows from the school library |
| **Parent** | Sees the books and materials assigned to their child (see Parent access) |

These are roles inside a school, not separate accounts. One person can be a teacher at a school and a parent of a pupil there.

## Joining a school

Everyone has one account for life, and the school manages only the membership.

**Secondary and university students, staff and parents with email:**

1. The school invites them by email, or
2. If the school's student list holds their email or phone number and they already have an account, they get a notification: "Activate your membership with Kings College?"
3. They accept. Nobody is added to a school without accepting.

**Primary pupils without email** (decided):

1. The school creates the pupil's account from its class list.
2. The pupil signs in with a **school code and a QR card or picture password**.
3. A parent is invited to link the account. Once linked, it also sits in the parent's family.

Proposed: school admins and teachers must use two-step sign-in, because they handle children's data.

## Classes

- Primary and secondary: school, then level (such as Primary 4 or SS2), then class
- Universities: school, then faculty and department, then course
- Each class has teachers, students and term dates. Classes and students can be imported from a file.

## Assigned reading and class materials

- A teacher assigns a book to a class or a student, with a due date and, optionally, chapters.
- A teacher adds class materials by subject. In release 1: documents, e-books and links. Video and audio uploads arrive with batch 5.
- Every upload needs the teacher to confirm "I have the right to share this". Anyone can report material, and staff can take it down.
- Students see a **My school** home: reading due, class materials by subject, and the school library.

## Books from the school library

A student can get a school library book in two ways (decided):

| Request | What happens |
| --- | --- |
| **Soft copy** | Opens in the app, if the school holds the digital rights or a class licence, or the work is public domain or openly licensed |
| **Hard copy** | Reserved and collected from the school library, like any library loan |

- **No printing** from any app (decided). There is no print button anywhere.
- Screenshots are blocked where the device allows it (Android). iPhone and web browsers can't fully block them, so protected school materials carry a light watermark with the reader's name (proposed).

## Class licences

- A school buys a licence for one class for one term or year. Every student in the class can open the book until it ends.
- Authors set the price per student. The service fee applies as for libraries.

## Rules the school sets

- Loan rules for the school library
- Which books suit each level (age ratings)
- Whether downloads for offline reading are allowed
- Parent access for university students

## Reports

| Report | For | Shows |
| --- | --- | --- |
| Class progress | Teacher | Each assignment: not started, reading, finished, overdue; time read |
| School usage | School admin | Reading by class and level, licences used, library loans |
| My child | Parent | Assigned books and their status |

## Leaving, transferring and graduating

| Event | What happens |
| --- | --- |
| **Transfer** | On request, the school transfers the student's profile to another school on the platform; the new school accepts |
| **Graduation** | The membership shows as **Graduated**. The student loses class licences, classes and every other student privilege |
| **Leaving** | The same, shown as **Left** |
| **A teacher leaves** | Their classes pass to another teacher; their uploaded materials stay with the school (proposed) |

In every case:

- The school keeps a record that the person attended, with dates and level.
- The account and personal notes stay with the person. For a child, they stay in the parent's family.

## Parent access

| School | Default | Parents see |
| --- | --- | --- |
| Primary and secondary | On | Assigned books, curriculum, progress and time read |
| University | Off; the school can turn it on | Curriculum and assigned materials only |

Proposed: for university students, parent access also needs the student's agreement, because they are adults. Parents never see notes.

## Statuses

| Thing | Statuses |
| --- | --- |
| School membership | Invited, waiting to activate, active, transferred, graduated, left, suspended |
| Assignment | Not started, reading, finished, overdue |
| Class licence | Active, ending soon, ended |
| Soft-copy or hard-copy request | Requested, ready, collected, declined |

## Pricing

School plans are **not decided**. Proposed: priced per enrolled student per term or year, in bands, with class licences bought separately.

# 5b. Screen inventory

**Every screen below is designed**, not only the key screens. Each one is drawn on phone and web (staff admin on web only; the marketing website at all widths), in light and dark, with its loading, empty, error and offline states. The key screens are simply reviewed first. Design in release order: release 1 first, then each batch.

Release codes: **R1** release 1; **B2** community; **B3** money and growth; **B4** library and integrations; **B5** rich media; **B6** intelligence.

## Marketing website

| Screen | Release |
| --- | --- |
| Home | R1 |
| For libraries (with plans and prices) | R1 |
| For schools (with plans) | R1 |
| For authors | R1 |
| About | R1 |
| Search results | R1 |
| Book page (public) | R1 |
| Author page (public) | R1 |
| Library page (public) | R1 |
| Help centre | R1 |
| Help article | R1 |
| Contact | R1 |
| Privacy | R1 |
| Terms | R1 |
| Sign up: choose an account type | R1 |
| Checkout (hand-off from the mobile app) | R1 |
| Membership payment (hand-off from the mobile app) | R1 |
| Page not found; service unavailable | R1 |

## Every account type (shared)

| Screen | Release |
| --- | --- |
| Sign up | R1 |
| Verify email | R1 |
| Sign in | R1 |
| Two-step code | R1 |
| Set up two-step sign-in | R1 |
| Forgot password | R1 |
| Reset password | R1 |
| Accept an invitation | R1 |
| Account switcher | R1 |
| Notifications | R1 |
| Notification settings | R1 |
| Settings: profile | R1 |
| Settings: security and devices | R1 |
| Settings: accessibility and low-data mode | R1 |
| Settings: privacy | R1 |
| Download my data | R1 |
| Delete my account (30-day wait, cancel) | R1 |
| Global search | R1 |
| Help and new support ticket | R1 |
| Support tickets | R1 |
| A support ticket | R1 |
| Report content (dialog) | R1 |
| "Continue on the website" hand-off (mobile) | R1 |
| You're offline | R1 |
| No permission | R1 |
| Page not found | R1 |
| Service unavailable | R1 |
| Desktop shell: title bar, app menu, scanner-ready sign | R1 |

## Reader account

| Screen | Release |
| --- | --- |
| Choose favourite subjects | R1 |
| Home | R1 |
| Search results | R1 |
| Libraries near me: list | R1 |
| Libraries near me: map | R1 |
| Library page | R1 |
| Join a library: choose a plan | R1 |
| Membership confirmed | R1 |
| Book page | R1 |
| Author page | R1 |
| Reviews | R1 |
| Write a review | R1 |
| Shelves: want to read, reading, finished | R1 |
| Alerts for wanted books | R1 |
| Basket | R1 |
| Checkout | R1 |
| Receipt | R1 |
| Donate (with optional tip) | R1 |
| Free reads: what's included and days left | R1 |
| Loans | R1 |
| Reservations | R1 |
| Collection code (full screen, for scanning) | R1 |
| E-book queue | R1 |
| Purchases | R1 |
| Downloads | R1 |
| E-book reader | R1 |
| Reading settings panel | R1 |
| Table of contents | R1 |
| Search in book | R1 |
| Highlight and note pop-up | R1 |
| Dictionary look-up | R1 |
| Read-aloud controls | R1 |
| Notes | R1 |
| Edit a note | R1 |
| Notes beside the book (tablet, open folding phone) | R1 |
| Export notes with citations | R1 |
| Memberships | R1 |
| Membership card | R1 |
| Family | R1 |
| Add a child and give consent | R1 |
| A child's reading | R1 |
| Approve a child's request | R1 |
| Child's home (simpler layout) | R1 |
| Book clubs | B2 |
| A book club | B2 |
| Create a book club | B2 |
| Chapter discussion | B2 |
| Messages | B2 |
| A conversation | B2 |
| Message request | B2 |
| Gift a book or membership | B3 |
| Pre-order | B3 |
| Badges | B3 |
| Reading goal and challenges | B3 |
| Flashcards from highlights | B3 |
| Audiobook player | B5 |
| Video book player | B5 |
| Ask for a call | B5 |
| Video call | B5 |
| Voice call | B5 |
| Live event | B5 |
| Recommendations | B6 |
| Translated edition picker | B6 |

## Author account

| Screen | Release |
| --- | --- |
| Identity check | R1 |
| Claim an existing author profile | R1 |
| Overview | R1 |
| My books | R1 |
| Publish: files | R1 |
| Publish: details | R1 |
| Publish: formats and ISBNs | R1 |
| Publish: prices and licence types | R1 |
| Publish: rights, copy protection, free reads | R1 |
| Publish: review and submit | R1 |
| Review status and requested changes | R1 |
| A book's statistics | R1 |
| Licences sold to libraries and schools | R1 |
| Sales | R1 |
| Payouts | R1 |
| Bank and tax details | R1 |
| Agreements with libraries | R1 |
| Donations | R1 |
| Public profile and pen name | R1 |
| Messages | B2 |
| Book clubs | B2 |
| Promotions | B3 |
| Discount codes | B3 |
| Pre-order set-up | B3 |
| Advance copies for reviewers | B3 |
| Pay-per-read and whole-library licence settings | B3 |
| Live events | B5 |
| Host a live event | B5 |
| Calls | B5 |

## Library account

| Screen | Release |
| --- | --- |
| Register: details and branches | R1 |
| Register: documents | R1 |
| Register: review and submit | R1 |
| Application status | R1 |
| Choose a plan | R1 |
| Dashboard | R1 |
| Reports | R1 |
| Desk: lend and return | R1 |
| Loans | R1 |
| Reservations to prepare | R1 |
| Orders to collect | R1 |
| Books | R1 |
| Add a book by ISBN | R1 |
| Add a book by hand | R1 |
| Import: upload a file | R1 |
| Import: match columns | R1 |
| Import: results and errors | R1 |
| A book and its copies | R1 |
| Stock for sale | R1 |
| Own digital books | R1 |
| Licence catalogue (authors' books) | R1 |
| Buy a licence | R1 |
| Licences held | R1 |
| Members | R1 |
| A member | R1 |
| Membership plans | R1 |
| Edit a membership plan | R1 |
| Earnings | R1 |
| Payouts and bank details | R1 |
| Agreements with authors | R1 |
| Fines | R1 |
| The library's plan, usage and invoices | R1 |
| Branches | R1 |
| A branch | R1 |
| Staff and roles | R1 |
| Invite staff | R1 |
| Loan rules | R1 |
| Settings | R1 |
| Shared inbox | B2 |
| Book clubs and events | B2 |
| Announcements | B2 |
| Discounts | B3 |
| Sponsored groups | B3 |
| Room and computer booking | B4 |
| Stocktake | B4 |
| Self-checkout kiosk | B4 |
| Impact reports | B4 |
| Developer: API keys | B4 |
| Developer: webhooks | B4 |
| Developer: delivery log | B4 |
| Calls | B5 |
| Rare works: scan and text recognition | B6 |

## School account

| Screen | Release |
| --- | --- |
| Register the school: details | R1 |
| Register the school: documents and submit | R1 |
| Application status | R1 |
| Choose a plan | R1 |
| Admin dashboard | R1 |
| Levels and classes | R1 |
| A class (admin view) | R1 |
| Import classes and students: upload, match, results | R1 |
| Students | R1 |
| A student | R1 |
| Transfer a student | R1 |
| Graduate a class | R1 |
| Pupil QR cards (printable sheet) | R1 |
| Staff and invitations | R1 |
| Rules | R1 |
| Parent access settings | R1 |
| Class licences: buy and held | R1 |
| Reports | R1 |
| The school's plan and invoices | R1 |
| School library: desk, books, import (library screens, school variant) | R1 |
| School library: soft-copy and hard-copy requests | R1 |
| Teacher: my classes | R1 |
| Teacher: a class and its assigned reading | R1 |
| Teacher: assign reading | R1 |
| Teacher: class materials | R1 |
| Teacher: add a material (with rights declaration) | R1 |
| Teacher: class progress | R1 |
| Teacher: a student's progress | R1 |
| Student: activate membership | R1 |
| Pupil sign-in: school code and QR card or picture password | R1 |
| Student: My school | R1 |
| Pupil: My school (simpler layout) | R1 |
| Student: materials by subject | R1 |
| Student: school library | R1 |
| Student: request a soft or hard copy | R1 |
| Student: my requests | R1 |
| Student: my history at the school | R1 |
| Parent: my children's schools | R1 |
| Parent: a child's assigned reading and curriculum | R1 |
| Parent: approve university access (student side) | R1 |
| Teacher: add video or audio | B5 |

## Staff admin (web only)

| Screen | Release |
| --- | --- |
| Sign in and two-step code | R1 |
| Dashboard | R1 |
| Library applications | R1 |
| Review a library application | R1 |
| School applications | R1 |
| Review a school application | R1 |
| Author identity checks | R1 |
| Book approvals | R1 |
| Review a book | R1 |
| Reports | R1 |
| Review a report (including teacher materials) | R1 |
| Appeals | R1 |
| An appeal | R1 |
| Tickets | R1 |
| A ticket | R1 |
| Find a person | R1 |
| A person | R1 |
| Temporary access to a library or school | R1 |
| Revenue | R1 |
| Payouts | R1 |
| Refunds | R1 |
| Approve a large refund (second person) | R1 |
| Ledger | R1 |
| Library and school plans | R1 |
| Help articles and website pages | R1 |
| Staff and roles | R1 |
| Rules by country | R1 |
| Audit log | R1 |
| System health | R1 |
| Settings | R1 |
| Analytics | R1 |
| Campaigns | B3 |
| Similar-text check results | B6 |

# 6. Key screens

These 14 screens come first, each on phone and desktop. For each one: what it is for, what it must show, what the person can do, and the cases to design. Every screen also needs loading, empty, error and offline states (Design requirements tab).

**These are the first screens to review, not the only ones.** Every screen in the Screen inventory tab is designed.

## 1. Website home

**For:** a first-time visitor, reader, library or author, deciding whether Bibliotheca is for them.

- **Shows:** one-sentence promise; a book and library search box; the three sides (readers, libraries, authors) with a way in for each; libraries and books near the visitor; how it removes the four barriers
- **Actions:** search; sign up as a reader; "Register your library"; "Publish your book"
- **Cases:** visitor's location unknown or refused

## 2. Book page

**For:** deciding whether to read, borrow or buy a book. Also a public page that search engines index.

- **Shows:** cover, title, author (pen name), formats (e-book, audiobook, video book, print), age rating, accessibility details, description, ratings; which of the reader's libraries have it, and nearby libraries that do; availability per format (open now, queue length, copies at each branch); full price to buy, including the service fee
- **Actions:** Read now; Join queue; Reserve a copy (choose branch); Add to basket; Free read (if eligible); Follow author; Share
- **Cases:** signed out; not a member of any library that has it; child account (age limit); withdrawn or hidden book; free reads used up

## 3. Reader home

**For:** getting back to reading, and seeing what needs attention.

- **Shows:** continue reading (with progress); reservations ready to collect, with deadline; loans due soon; queue positions; daily goal and badge progress; club events today; suggestions from the reader's own libraries, with the reason for each
- **Actions:** Continue reading; Show collection code; Renew loan; open a club
- **Cases:** new reader with no library and no books; offline; free-reads countdown

## 4. E-book reading screen

**For:** reading. The most important screen; it must be calm, with menus out of the way.

- **Shows:** the page only, until the reader taps. Then: chapter, progress, time left in chapter, and the tools
- **Actions:** turn pages or scroll; highlight; add note; bookmark; table of contents; search in book; read aloud; reading settings (light, dark, sepia; text size; spacing; dyslexia-friendly font); download for offline
- **Cases:** licence ends while reading; offline with the book downloaded; offline without it; protected book on a 6th device; picking up from another device ("Continue from page 112?")

## 5. Notes on a tablet or open folding phone

**For:** studying, with the book and notes side by side.

- **Shows:** book on one side; notes and highlights for this book on the other, linked to their place in the text
- **Actions:** add, edit and delete notes; jump from a note to its place; filter by chapter or colour; export notes
- **Cases:** the device is folded or rotated mid-task; a note on a book whose licence has ended (notes stay)

## 6. Libraries near me (map)

**For:** finding and choosing a library to join.

- **Shows:** a map and a list, kept in sync; for each library: name, distance, branches, opening hours, free or paid plans, plan prices, and whether it offers family plans and digital books
- **Actions:** search an area; filter (free, family plan, digital books, open now); open a library; Join library
- **Cases:** location refused (ask for a town instead); no libraries nearby (show digital-first libraries anywhere); map fails to load (list still works); screen reader users (the list is the main view)

## 7. Checkout

**For:** paying once for a basket with several sellers.

- **Shows:** items grouped by seller, each with a subtotal; full prices including service fee; "Includes N service fee" line; pickup branch and collection window for printed books; total; payment method
- **Actions:** remove an item; change pickup branch; Pay (labelled with the amount, such as "Pay ¤3,300")
- **Cases:** stock held for 15 minutes and running out; an item sold out; payment fails; child account needs a parent's approval; arriving from a mobile app hand-off

## 8. Library front desk (lend and return)

**For:** a librarian with a queue of people. Speed matters most.

- **Shows:** one scan field, always focused; after scanning a card: the member, their status, current loans, reservations ready, fines; after scanning a book: title, copy, due date
- **Actions:** scan card, scan book, Lend; scan book, Return; renew; take a fine payment; undo the last action
- **Cases:** membership overdue or suspended; book reserved for someone else; member at their loan limit; unknown barcode; desk offline (lending paused, with a clear banner); camera scanning on a phone

## 9. Library dashboard

**For:** the library owner's and librarians' view of today and this month.

- **Shows:** loans and returns today; overdue items; reservations to prepare; new members; active members against the plan limit; earnings this month; things waiting (messages, orders to collect)
- **Actions:** open any item; move up a plan; invite staff
- **Cases:** new library with no data; plan in grace period or restricted; over the member limit

## 10. Author overview

**For:** an author checking how their books are doing.

- **Shows:** earnings (held, ready, paid); sales and licences over time; free reads that led to purchases; books by status; things waiting (review results, messages, event requests)
- **Actions:** Publish a book; open a book's statistics; request a payout
- **Cases:** identity check not done; no books yet; payout failed; bank details missing

## 11. Author: publish a book

**For:** publishing without help, in clear steps.

- **Steps:** 1. Files (manuscript, cover, audio or video) with upload progress and file checks; 2. Details (title, contributors, subjects, age rating, accessibility); 3. Formats and ISBNs; 4. Prices and library licences; 5. Rights, copy protection, free reads opt-in, authorship declaration; 6. Review and submit
- **Actions:** save and leave; go back to any step; Submit for review
- **Cases:** identity check needed first; a file blocked by checks; review asks for changes; similar-text check flags a match

## 12. Staff: review a library application

**For:** a verification officer deciding on an application.

- **Shows:** application details; uploaded documents in a viewer beside the decision panel; checks done (location, registration number); history and notes
- **Actions:** Approve; Reject (reason required); Ask for more information (message required); next application
- **Cases:** a document failed the virus scan; documents are unreadable; the same registration number was used before

## 13. Teacher: a class and its assigned reading

**For:** a teacher setting and tracking reading for one class.

- **Shows:** class name, level, term and students; assignments with due dates; for each assignment, how many students have not started, are reading, have finished or are overdue; class materials by subject
- **Actions:** Assign reading (choose a book, chapters and due date); Add material (document, e-book or link, with the rights declaration); open a student's progress; send a reminder to the class
- **Cases:** the book has no class licence yet (offer to ask the school admin); a new class with no students; term ended; on a phone between lessons

## 14. Student: My school

**For:** a student seeing everything their school gives them in one place.

- **Shows:** reading due, soonest first; class materials by subject; the school library with search; requests in progress (soft or hard copy); for primary pupils, a simpler layout with large covers and fewer words
- **Actions:** Continue reading; open a material; Request soft copy; Request hard copy; switch to their personal reader account
- **Cases:** graduated or left (the school's content is gone, history remains); soft copy not available (offer a hard copy); offline with downloads allowed or not allowed by the school

# 7. Journeys and statuses

The first three journeys are prototyped in phase 1. Each step is one thing the person does or sees.

## Journeys to prototype in phase 1

### A reader joins a library

1. Searches for libraries near them, on a list or map
2. Opens a library and compares its plans
3. Chooses a plan. A free plan joins at once; a paid plan goes to payment (full price shown, including the service fee). On mobile, payment hands off to the website
4. Gets a membership card with a scannable code

### A reader borrows a printed book

1. Finds the book and reserves a copy at a chosen branch
2. Gets a notification when it's ready, with a collection deadline
3. Shows a code at the desk; the librarian scans it and the book
4. Gets reminders before the due date, and can renew if nobody is waiting
5. Returns it at the desk and gets a receipt notification

### An author publishes

1. Passes the identity check (only before the first book)
2. Uploads files and fills in details, prices, licence types and rights
3. Submits the book; staff review it, including a similar-text check
4. Gets the result: published, or changes needed with the reasons
5. The book goes on sale and appears in search

## Other main journeys

### A reader reads an e-book

1. Opens the book under their library's licence, or joins the queue for a one-copy licence
2. Reads, highlights and writes notes
3. Downloads it to read offline
4. Picks up at the same place on another device

### A reader buys books

1. Adds books from different sellers to the basket
2. Pays once; this creates one order per seller
3. E-books open straight away; printed books are collected from a branch within 7 days

### A library registers

1. Fills in its details: name, branches, location
2. Uploads its government documents
3. Waits for review, or answers a request for more information
4. Is approved and chooses a plan (Community is free)
5. Imports its books and invites its staff

### A library licenses an author's book

1. Finds the book in the licence catalogue
2. Compares the licence types the author offers
3. Buys a licence (full price shown, including the service fee)
4. The book appears in the library's catalogue for members

### A parent manages a child

1. Adds a child to the family and gives consent
2. Sets limits: age range, daily goal, approval before buying or joining a club
3. Approves requests
4. Sees what the child is reading

### A book club meets

1. Someone creates a club and chooses a book and schedule
2. Members discuss each chapter; later chapters stay hidden until read
3. The host starts a live session; members join by video or voice, with captions

### A school sets up a term

1. Registers the school with its documents, and staff approve it
2. Imports levels, classes and students from a file
3. Students with email get an invite; primary pupils get QR cards, and parents get an invite to link
4. Teachers accept their invitations and see their classes

### A teacher assigns reading

1. Opens a class and chooses Assign reading
2. Picks a book the class can open, with chapters and a due date
3. Students see it under reading due; parents see it under their child
4. The teacher follows progress and sends a reminder to those behind

### A student gets a school library book

1. Searches the school library
2. Requests a soft copy (opens in the app) or a hard copy (collected at the school library)
3. Reads it; the teacher sees progress if it was assigned

### A student graduates

1. The school marks the class as graduated at the end of the final term
2. Class licences and materials disappear; the record of attending stays
3. The student keeps their account and notes as a reader

## Statuses the screens must show

Every status needs a clear, consistent label that does not rely on colour alone: a word, plus an icon or shape. The **tone** column says which status-label style to use.

| Thing | Status | Tone |
| --- | --- | --- |
| Library application | Draft | Neutral |
|  | Submitted, in review | In progress |
|  | Needs information | Warning |
|  | Approved | Positive |
|  | Rejected | Negative |
| Library plan | Active | Positive |
|  | Unpaid, in grace period (14 days) | Warning |
|  | Over member limit (60 days to move up) | Warning |
|  | Restricted | Negative |
| Reader membership | Pending | In progress |
|  | Active | Positive |
|  | Payment overdue | Warning |
|  | Suspended | Negative |
|  | Ended | Neutral |
| Account | Invited | Neutral |
|  | Active | Positive |
|  | Suspended | Negative |
|  | Being deleted (days left) | Warning |
|  | Deleted | Neutral |
| Author identity check | Not started | Neutral |
|  | Checking | In progress |
|  | Verified | Positive |
|  | Failed | Negative |
| Book | Draft | Neutral |
|  | In review | In progress |
|  | Changes needed | Warning |
|  | Published | Positive |
|  | Hidden after a complaint | Warning |
|  | Withdrawn | Neutral |
| E-book licence | Active | Positive |
|  | Ending soon | Warning |
|  | Monthly limit reached (pay per read) | Warning |
|  | Ended | Neutral |
| Printed copy | Available | Positive |
|  | Reserved, on loan | In progress |
|  | Overdue | Warning |
|  | Lost or damaged | Negative |
| Reservation | Waiting (place in queue) | In progress |
|  | Ready to collect (deadline) | Positive |
|  | Collected | Neutral |
|  | Expired, cancelled | Neutral |
| One-copy e-book loan | Waiting (place in queue) | In progress |
|  | Active (days left) | Positive |
|  | Returned, expired | Neutral |
| Free reads | Not started | Neutral |
|  | Active (reads and days left) | Positive |
|  | Ended | Neutral |
| Order | Pending | In progress |
|  | Paid, ready to collect | Positive |
|  | Completed | Neutral |
|  | Cancelled, refunded | Neutral |
| Payment | Pending | In progress |
|  | Succeeded | Positive |
|  | Failed | Negative |
|  | Refunded | Neutral |
| Payout to a seller | Held (until date) | In progress |
|  | Ready, sent | In progress |
|  | Paid | Positive |
|  | Failed | Negative |
| Uploaded file | Uploading, checking, processing | In progress |
|  | Ready | Positive |
|  | Blocked | Negative |
| Support ticket | Open, assigned | In progress |
|  | Waiting for you | Warning |
|  | Resolved | Positive |
| Abuse report | Reported, in review | In progress |
|  | Action taken | Positive |
|  | Dismissed | Neutral |
|  | Appealed | Warning |
| Call or live event | Requested | In progress |
|  | Scheduled | Neutral |
|  | Live | Positive |
|  | Ended | Neutral |
|  | Declined | Negative |

School statuses (school membership, assignment, class licence, soft-copy or hard-copy request) are listed in the Schools tab and use the same tones: active and finished are Positive; waiting and reading are In progress; overdue and ending soon are Warning; graduated, left and ended are Neutral; suspended and declined are Negative.

# 8. Permissions and privacy

Who can see what decides which screens show which data. Hide what a person can't see; never show it greyed out with a lock unless they can request it.

## Who sees a reader's data

| Data | The reader | Parent (child's data) | Librarian | Author | Platform staff |
| --- | --- | --- | --- | --- | --- |
| Profile and contact details | Sees, edits | Sees | Sees (own members) | No | Support only, logged |
| Books read, titles | Sees | Sees | Own library's books only | No | No |
| Reading progress and time | Sees | Sees | Own library's books only | Totals only | No |
| Notes and highlights | Sees, edits | **No** | No | No | No |
| Purchases | Sees | Sees | Own library's sales | Totals only | Finance only |
| Loans, reservations, fines | Sees | Sees | Own library | No | Support only, logged |
| Private messages | Sees | No | No | No | Only when reported |
| Badges | Sees, chooses to show | Sees | No | No | No |

Where a reader is told that others can see something (a librarian or a parent), the screen says so plainly, such as "Your librarian can see your progress in this library's books."

## Library staff roles (proposed)

| Can | Owner | Manager | Librarian |
| --- | --- | --- | --- |
| Lend, return, reserve, take fine payments | Yes | Yes | Yes |
| Add and edit books and copies | Yes | Yes | Yes |
| Manage members and membership plans | Yes | Yes | Members only |
| Answer the shared inbox; run clubs and events | Yes | Yes | Yes |
| Buy licences, set prices and discounts | Yes | Yes | No |
| See earnings and payouts | Yes | Yes | No |
| Manage branches, staff, loan rules | Yes | Branches and rules | No |
| Change the library's plan, delete the library | Yes | No | No |

A library can create custom roles on the Growth and Network plans. Staff sign in to one library at a time and switch libraries from the account menu.

## School roles

| Can | School admin | School library | Teacher | Student | Parent |
| --- | --- | --- | --- | --- | --- |
| Set up classes, import students, invite staff | Yes | No | No | No | No |
| Buy class licences; see the school's plan | Yes | No | No | No | No |
| Lend and manage the school library | Yes | Yes | No | No | No |
| Assign reading and add materials | No | No | Own classes | No | No |
| See progress on assigned reading | All classes | No | Own classes | Own | Own child (primary, secondary) |
| See a student's personal notes | No | No | No | Own | No |
| See curriculum and assigned materials | Yes | No | Own classes | Own | Own child; university only if allowed |
| Transfer or graduate a student | Yes | No | No | No | No |

Teachers see progress only on books they assigned, never a student's other reading.

## Platform staff teams (proposed)

| Team | Can |
| --- | --- |
| Verification | Review library documents, author identity results, and books |
| Moderation | Review reports, hide content, warn, suspend or ban; handle appeals (a different reviewer) |
| Support | Answer tickets, find a person, request time-limited access to a library's data |
| Finance | See revenue, payouts and the ledger; approve refunds (large ones need a second person) |
| Growth | Edit the website, help articles and campaigns |
| System admins | Manage staff, roles and country rules; see the audit log |

Every sensitive action is logged and shown in the audit log: who, what, when and why.

# 9. Notifications

The product picks the channel for each message and respects each person's preferences and quiet hours (proposed). Design the in-app list, the push and email templates, and the notification settings screen. Messages marked **Required** can't be turned off.

## Readers

| Message | In app | Push | Email | Required |
| --- | --- | --- | --- | --- |
| Reservation ready to collect, with deadline | Yes | Yes | Yes | Yes |
| Reservation about to expire (1 day left) | Yes | Yes | – | – |
| Loan due in 2 days; due today; overdue | Yes | Yes | Yes | Yes |
| Your turn in the queue for an e-book | Yes | Yes | Yes | – |
| Order paid; ready to collect; refunded | Yes | Yes | Yes | Yes |
| Membership renewing soon; payment failed | Yes | Yes | Yes | Yes |
| New message; message request | Yes | Yes | – | – |
| Club event starting soon; live now | Yes | Yes | – | – |
| Badge earned; daily goal reminder | Yes | Yes | – | – |
| Free reads ending in 3 days | Yes | – | Yes | – |
| New sign-in; account deletion started | Yes | – | Yes | Yes |

## Parents

| Message | In app | Push | Email | Required |
| --- | --- | --- | --- | --- |
| A child asks to buy or join a club | Yes | Yes | – | Yes |
| Weekly reading summary per child | Yes | – | Yes | – |

## Libraries

| Message | In app | Push | Email | Required |
| --- | --- | --- | --- | --- |
| Application: needs information; approved; rejected | Yes | – | Yes | Yes |
| Plan payment failed; grace period ending; restricted | Yes | Yes | Yes | Yes |
| Near or over the member limit | Yes | – | Yes | Yes |
| Reservations to prepare today | Yes | Yes | – | – |
| New message in the shared inbox; call request | Yes | Yes | – | – |
| Licence ending soon; pay-per-read limit reached | Yes | – | Yes | – |
| Payout sent; payout failed | Yes | – | Yes | Yes |
| Staff invitation accepted | Yes | – | – | – |

## Authors

| Message | In app | Push | Email | Required |
| --- | --- | --- | --- | --- |
| Identity check passed; failed | Yes | – | Yes | Yes |
| Book review: published; changes needed | Yes | Yes | Yes | Yes |
| A library bought a licence | Yes | Yes | – | – |
| New sale or donation (can be grouped daily) | Yes | Yes | – | – |
| Payout sent; payout failed | Yes | – | Yes | Yes |
| New message; call or event request | Yes | Yes | – | – |

## Schools

| Message | To | In app | Push | Email | Required |
| --- | --- | --- | --- | --- | --- |
| Invitation or "Activate your membership with the school?" | Student, staff, parent | Yes | Yes | Yes | Yes |
| New reading assigned; due tomorrow; overdue | Student | Yes | Yes | – | – |
| New reading assigned to your child | Parent | Yes | Yes | – | – |
| Soft-copy or hard-copy request ready; declined | Student | Yes | Yes | – | – |
| Class licence ending soon | School admin | Yes | – | Yes | – |
| Transferred; graduated | Student, parent | Yes | – | Yes | Yes |
| Import finished, with errors to fix | School admin | Yes | – | Yes | – |

## Platform staff

Staff see queue counts in their app (applications, books, reports, tickets). They get email only for urgent items, such as a failed payout run or a second approval needed for a large refund.

## Rules for writing them

- Lead with what happened and what to do: "Your copy of *Half of a Yellow Sun* is ready. Collect it by 14 March."
- Every notification opens the screen where the person can act.
- Children get notifications written for their age, and never marketing.
- Bulk messages (announcements, campaigns) never delay urgent ones.

# 10. Content and terms

The product speaks like a helpful librarian: warm, plain and brief. Use real words in mock-ups, never lorem ipsum, because copy length changes layouts.

## Voice

- Plain, friendly sentences in sentence case
- Short: one idea per sentence
- Speak to the person as "you"; the product is "we" only when it did something ("We sent a code to your phone")
- Calm about problems; never blame the person
- Kind to children: simple words, encouraging, never shaming (no "You failed your goal")

## Words to use

| Use | Not | Meaning |
| --- | --- | --- |
| Library | Organisation, tenant | A library on the platform, with one or more branches |
| Branch | Location, site | One physical place of a library |
| Member | Patron, user | A reader who has joined a library |
| Membership | Subscription | A reader's place in a library, free or paid |
| Plan | Tier, package | What a library pays the platform for, or a membership option |
| Loan | Checkout, borrow record | A book a reader has borrowed |
| Reservation | Hold | A copy kept for a reader to collect |
| Queue | Waitlist | Readers waiting for a one-copy e-book |
| Licence | Rights, access | What a library buys to lend an author's e-book |
| Free read | Trial, sample | One of the three free books in 21 days |
| Service fee | Commission, platform cut | The fee added to a sale |
| Book club | Room | A group that reads and talks about books |
| Two-step sign-in | MFA, 2FA | A code needed after the password |
| Pen name | Alias, pseudonym | The name an author publishes under |

School words:

| Use | Not | Meaning |
| --- | --- | --- |
| Account type | Tenant, workspace | Reader, author, library or school, chosen in the account switcher |
| School | Institution | A primary school, secondary school or university |
| Class | Group, cohort | Students taught together; at a university, a course |
| Assigned reading | Homework, task | A book a teacher set, with a due date |
| Class materials | Resources, files | Documents, e-books and links a teacher shares |
| Class licence | Bulk licence | A licence for one class for one term or year |
| Soft copy | E-copy, PDF | A digital copy opened in the app |
| Hard copy | Physical copy | A printed copy collected from the library |
| Graduated | Alumni, inactive | A student who finished at the school |

## Copy patterns

| Element | Pattern | Example |
| --- | --- | --- |
| Button | Verb + object; never "Submit" or "OK" | Renew loan; Publish book; Join library |
| Pay button | Says the amount | Pay ¤3,300 |
| Confirmation dialog | Title asks the question; buttons repeat the action | "Cancel this reservation?" Cancel reservation / Keep it |
| Destructive action | Says what is lost and whether it can be undone | "Delete this note? You can't undo this." |
| Error | What happened, then how to fix it, then Retry | "We couldn't load your loans. Check your connection and try again." |
| Empty state | Why it's empty, then the next step | "No loans yet. Find a book at your library." |
| Offline | What still works | "You're offline. Downloaded books and notes still work." |
| Success | What happened, in the past tense | "Loan renewed until 28 March." |
| Status | The word from the Journeys and statuses tab, plus an icon | Ready to collect |

## Numbers, dates and prices

- Dates: "14 March" or "14 March 2027" when the year differs; relative for near times ("in 2 days", "today")
- Times follow the device's 12- or 24-hour setting
- Thousands use the local separator; mock up with commas
- Prices use ¤ until the currency is chosen (Pricing and money tab)
- Durations in words: "3 hours 20 minutes left in book"

## Translation

Several languages will be needed later. Leave room for text up to 40% longer than English, don't put text in images, and don't build sentences from fragments, because word order changes between languages.

# 11. Design requirements

The look is warm like an old library but modern, accessibility to WCAG 2.2 AA is required, and one set of tokens must work on every platform.

## Visual direction

The owner's direction so far:

- **Warm, like an old library, but modern**
- **Glass panels and a modern software-product look**

Beyond that, the direction is open. Show one or two options before designing many screens.

- **Glass panels can hurt readability.** Text on glass must still meet the contrast rules below. Provide solid versions for "reduce transparency" settings and low-end phones.
- **The reading screen is the most important screen.** It should be calm, with menus out of the way, and no glass behind the text.
- **Each audience works differently.** Readers browse and relax; librarians work fast at a busy desk; authors check sales and publish; staff work through queues. The apps share a design system, not a layout. Library, school admin and staff screens can be denser; primary pupils' screens simpler, with larger covers and fewer words.
- Book covers carry a lot of colour. Keep the interface around them quiet.

## Accessibility (decided: WCAG 2.2 AA)

Disability is one of the four barriers the product exists to remove, so this is required, not optional.

- Text contrast at least 4.5:1, or 3:1 for large text, icons and control borders
- Touch targets at least 44 by 44 px on mobile. This is stricter than WCAG 2.2 AA's 24 px minimum, on purpose
- Visible keyboard focus on every control, never hidden behind sticky bars or panels
- Status is never shown by colour alone
- Works at 200% text size, and at 320 px wide without sideways scrolling
- Anything done by dragging (map, reordering) also works with taps or keys
- Sign-in codes can be pasted; no puzzles or memory tests to sign in
- Help sits in the same place on every screen
- Respects "reduce motion" and "reduce transparency" settings
- Reading screen: light, dark and sepia pages; adjustable text size and spacing; a dyslexia-friendly font option; read-aloud
- Captions for video books, calls and live events

## Themes

Light and dark themes for every app, plus sepia for the reading page.

## States for every screen

- **Loading**: shaped like the content that's coming, not just a spinner
- **Empty**: says why it's empty and offers the next step
- **Error**: says what happened and how to fix it, with a retry
- **Offline**: says what still works. Downloaded books and notes work offline; lending at the desk is paused
- **No permission**: says who can give access

## Low-end phones and slow internet

- Design for a mid-range Android phone on a slow connection first
- Images and covers load small first; nothing important depends on a large image
- Glass and blur effects fall back to solid panels automatically on weak devices

## Design tokens

One set of tokens (colour, type, spacing, radius, shadow, blur, motion) will be turned into code for every platform. Name them by role, not by colour.

| Good | Not |
| --- | --- |
| surface, surface-raised, surface-glass | white, grey-100 |
| text, text-muted, text-on-accent | black, dark-grey |
| accent, accent-hover | green-600 |
| status-positive, status-warning, status-negative, status-progress, status-neutral | green, amber, red |
| reading-page-light, reading-page-sepia, reading-page-dark | cream |

Please deliver the tokens as Figma variables with light and dark modes. A JSON export in the W3C design tokens format is welcome.

## Technical limits

| App | Built with |
| --- | --- |
| Marketing website, Bibliotheca web app, staff admin | Next.js (React), in JavaScript |
| Bibliotheca mobile app | Kotlin for Android and iOS (Compose Multiplatform proposed) |
| Bibliotheca desktop app | Rust with Tauri (proposed), which shows the web designs in a native window |

Mobile components should follow each platform's habits where it matters: back gestures, share sheets, date pickers and system fonts.

## What to deliver

1. **Visual direction**: one or two options for the overall look
2. **Design system**: tokens, type scale, icons and components (buttons, fields, lists, tables, cards, tabs, menus, dialogs, notifications, status labels, book covers, progress, map pins, plan cards, price breakdown, scan field), in light and dark
3. **14 key screens**, on phone and desktop (Key screens tab)
4. **Clickable prototypes** of three journeys: a reader joins a library, a reader borrows a printed book, an author publishes
5. **Every screen** in the Screen inventory tab (264 screens), on phone and web, in light and dark, with every state, after items 1 to 4 are agreed. Every screen is required, not only the key screens

Deliver in Figma, set up as the Handoff and acceptance tab describes.

# 12. Handoff and acceptance

A screen is done when it passes the checklist below and a developer can build it from Figma without asking questions.

## How we work together (proposed)

1. **Kick-off**: walk through this pack together; the designer lists questions
2. **Visual direction**: one or two options shown on three screens (website home, book page, e-book reading screen)
3. **Design system** and the **12 key screens**, reviewed in batches of three or four
4. **Prototypes** of the three journeys, tested with at least five people
5. **Phase 2**: every screen in the Screen inventory, by account type and in release order, with progress tracked against that list

Reviews happen once a week. Feedback is left as comments in Figma, so nothing is lost in chat.

## Figma set-up

| Page | Holds |
| --- | --- |
| Cover | Project name, version, status of each page |
| Foundations | Tokens as variables (light, dark, sepia), type scale, spacing, grids, icons |
| Components | Every component with its variants and states |
| Public website | Screens by section |
| Reader | Screens by section, phone and web |
| Library | Screens by section, phone and web |
| Author | Screens by section, phone and web |
| Staff | Screens by section, web |
| Prototypes | The three journeys, linked |
| Archive | Old options, kept for reference |

- Name frames `App / Section / Screen / State / Device`, such as `Reader / Discover / Book page / Loaded / Phone`
- Name component variants by property, such as `Button / Primary / Large / Disabled`
- Use auto layout so screens stretch between the widths in the Apps and navigation tab
- Use real copy from the Content and terms tab, and prices shown with ¤

## Done checklist for each screen

- [ ] Phone and desktop (and tablet or folding phone where the screen needs it)
- [ ] Light and dark themes
- [ ] Loading, empty, error and offline states, plus the cases in the Key screens tab
- [ ] Uses only design-system components and tokens
- [ ] Text contrast and touch targets checked
- [ ] Focus order marked for keyboard and screen reader users
- [ ] Works at 200% text size (a sample frame)
- [ ] Statuses use a word and an icon, not colour alone
- [ ] Prices show the full amount, with the service fee line where needed
- [ ] Copy follows the Content and terms tab; no "Submit"
- [ ] Long text (40% longer) doesn't break the layout
- [ ] Notes for developers on behaviour that a static frame can't show

# 13. Open questions

These are not decided yet. The owner decides each one; the designer shows options where a question changes a screen. Items 3 to 5 would change rules the owner had already decided, so they need an explicit yes or no.

| # | Question | Why it matters for design | Status |
| --- | --- | --- | --- |
| 1 | Which country launches first, with which currency and languages? | Price format, payment methods, the age a child's account becomes their own | Open |
| 2 | What do library plans cost, and are the member limits right? | Plan cards and the "for libraries" page | Open |
| 3 | Should the service fee drop for paid library plans (10%, 6%, 4%, 3%) instead of a flat 10%? | Prices on book pages, checkout, plan pages | Decided |
| 4 | Should donations carry no platform fee, with an optional tip instead of 10% on top? | Donate screen and receipts | Decided |
| 5 | Should authors' e-books open under library licences (one copy, pay per read, whole library), replacing "unlimited by default"? | Book page availability, queues, the licence catalogue | Decided |
| 6 | Can readers buy inside the mobile apps, or only on the website? | Mobile checkout and hand-off screens. App store rules vary by country and keep changing | Open |
| 7 | What is the final product name and logo? | Brand, website, app icons | Open |
| 8 | Decided: the desktop app reuses the web designs (Tauri). | Scope of the design work | Decided |
| 9 | How long can downloaded books stay offline before a licence check: 30 days? | Offline messages on the reading screen | Open |
| 10 | Is there a paid plan for readers? | Reader settings and upgrade screens | Later |
| 11 | Do sponsored memberships launch with the product? | Sponsor sign-up, library "sponsored groups" screen | Open |
| 12 | When does delivery of printed books start? | Checkout and order screens | Later |
| 13 | How do translated books appear? | Book page formats and the reading screen | Later |

## School questions

| # | Question | Why it matters for design |
| --- | --- | --- |
| 14 | What do school plans cost: per student, per term or per year? | School plan pages and the school admin's billing screen |
| 15 | Must a university student agree before parents get access? | Consent screens for students and parents |
| 16 | Do protected school materials carry a watermark with the reader's name? | The reading screen for school content |
| 17 | Can a school allow offline downloads per class, or only for the whole school? | Download controls on My school and the rules screen |

# SEO and AEO

How people find Bibliotheca through search engines (SEO) and AI answer engines (AEO). Discoverability through SEO and AEO is decided; the details are proposed.

## What gets found

| Page | URL pattern (proposed) | Why it matters |
| --- | --- | --- |
| Book | `/books/<slug>-<id>` | People search for titles and authors |
| Author | `/authors/<slug>-<id>` | Authors share their page |
| Library | `/libraries/<slug>-<id>` | "Library near me" searches |
| School (public profile, if the school opts in) | `/schools/<slug>-<id>` | Parents and students |
| Subject and city listings | `/subjects/<slug>`, `/libraries/in/<city>` | Long-tail searches |
| Help articles | `/help/<slug>` | Answers to common questions |

Signed-in app pages are never indexed.

## Technical rules

- Server-rendered HTML for every public page, readable without JavaScript.
- One canonical URL per page; `rel="canonical"` on variants.
- Structured data (JSON-LD, schema.org): `Book` with `workExample` per format and ISBN, `Person` for authors, `Library` with address and opening hours, `Organization` for the company, `FAQPage` on help pages where it fits, `BreadcrumbList`.
- XML sitemaps split by type, updated from events (`books.book.published.v1`, `library.application.decided.v1`).
- `robots.txt` allows public pages and blocks app, admin and API hosts.
- Core Web Vitals in the "good" range on public pages.
- `hreflang` once more than one language ships.
- Open Graph and social cards for books, authors and libraries.

## AEO (answer engines)

- Clear, factual first paragraphs: what the book is, who wrote it, where to borrow or buy it, in plain sentences.
- Consistent facts across pages (title, author, availability) so engines can trust them.
- Help articles written as direct answers to real questions ("How do I join a library on Bibliotheca?").
- An `llms.txt` file listing the most useful public pages (an emerging convention; low cost).
- No content hidden behind scripts or tabs on public pages.

## Content

- Every public book page needs a real description; authors are prompted for one when publishing.
- Library pages show branches, hours, plans and digital collections.
- Avoid thin duplicate pages: one page per book (grouped by ISBN), listing which libraries have it.

## Measuring

- Search console data per domain, monthly review.
- Track sign-ups and library joins that started on a public page.

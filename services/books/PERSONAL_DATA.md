# Personal data in books

Every personal field this service stores, and how the erasure worker removes it after the 30-day wait (`users.erasure.requested.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `book_contributors` | `name` | The names on the cover, which are public | Kept: they describe the book, not an account |

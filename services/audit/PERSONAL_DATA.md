# Personal data in audit

Every personal field this service stores, and how the erasure worker removes it after the 30-day wait (`users.erasure.requested.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `audit_records` | `actor_account_id` | Who did a sensitive action, kept 7 years | Kept (proposed): a record of what staff did, with no name or contact detail. Needs legal advice before launch |

No names, emails or free text are stored: events carry IDs and codes only, and the rules refuse anything else.

# Personal data in notification

Every personal field this service stores, and how it is removed after the 30-day wait. See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `inbox` | `account_id`, message types, and the IDs of what they are about | The person's in-app messages | Deleted on `users.account.deleted.v1`; every item after 90 days |
| `preferences` | `_id` (the account ID), channels, quiet hours and time zone | To send what the person wants, when they want it | Deleted on `users.account.deleted.v1` |

Passing through, never stored or logged: the address and the secret link in a message from `auth`. They go into the email job (ADR 0022).

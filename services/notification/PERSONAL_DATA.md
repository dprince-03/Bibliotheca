# Personal data in notification

Every personal field this service stores, and how it is removed after the 30-day wait. See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `inbox` | `account_id`, message types, and the IDs of what they are about | The person's in-app messages | Deleted on `users.account.deleted.v1`; every item after 90 days |
| `devices` | `account_id`, platform, push token, when last seen | To send push to the person's phones | Deleted on `users.account.deleted.v1`, at sign-out, or 270 days after the app last registered |
| `preferences` | `_id` (the account ID), channels, quiet hours and time zone | To send what the person wants, when they want it | Deleted on `users.account.deleted.v1` |

Passing through, never stored or logged: the address and the secret link in a message from `auth` or `library`, and the address `auth` gives for a "new sign-in" email. They go into the email job (ADR 0022).

# Personal data in notification

Every personal field this service stores, and how the erasure worker removes it after the 30-day wait (`users.erasure.requested.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| – | – | No personal data stored yet | – |

Passing through, never stored or logged: the address and the secret link in a message from `auth`. They go into the email job (ADR 0022).

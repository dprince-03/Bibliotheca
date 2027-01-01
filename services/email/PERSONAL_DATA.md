# Personal data in email

Every personal field this service stores, and how it is removed after the 30-day wait. See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `deliveries` | `account_id`, template, language, status, times | To answer "I never got the email" | Deleted on `users.account.deleted.v1`; every row after 90 days. An invitation's row has no account ID |
| RabbitMQ dead-letter queues | the address, sometimes a secret link | So staff can send the email once the cause is fixed | Not by account: RabbitMQ deletes every dead job after 7 days |

Passing through, never stored in the database or logged: the address and the link in each job. A job waiting to be tried again keeps them in RabbitMQ for about 7 hours at most.

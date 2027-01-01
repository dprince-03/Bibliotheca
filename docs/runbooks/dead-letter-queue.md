# Dead-letter queue

A job failed every retry (30 s, 2 min, 10 min, 1 h, 6 h) and moved to `<job>.dlq`. The owning team is alerted.

## Check

1. Open the queue dashboard: which queue, how many jobs, the oldest job's age.
2. Read the error recorded with the job (no personal data is in it, only IDs).
3. Find the trace by its trace ID in Tempo to see where it failed.

`email` has two dead-letter queues, `email.send.requested.v1.urgent.dlq` and `.bulk.dlq`. Each job's `x-reason` header says why it failed, and the `deliveries` table has its history. A dead email job holds the person's address and sometimes a secret link: don't open the body, and don't copy it anywhere. RabbitMQ deletes it after 7 days (proposed 2027-01-01).

## Common causes

| Cause | Fix |
| --- | --- |
| A dependency was down longer than the retries | Once it is healthy, move the jobs back to the main queue |
| Bad input (a corrupt file, an invalid import row) | Mark the job failed for good; tell the person through the owning service |
| `EMAIL_REFUSED`: the provider won't take our email, such as from a domain not verified with it | Fix the provider's set-up, then move the jobs back |
| A bug | Fix and deploy, then move the jobs back |

## Moving jobs back

Use the admin script in `scripts/` (Go) to move jobs from `<job>.dlq` to `<job>` in batches of 100, watching the error rate. Jobs are idempotent, so a retry is safe.

## Record

Add a note to the incident or ticket with the queue, the count, the cause and the action.

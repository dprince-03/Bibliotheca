# Dead-letter queue

A job failed every retry (30 s, 2 min, 10 min, 1 h, 6 h) and moved to `<job>.dlq`. The owning team is alerted.

## Check

1. Open the queue dashboard: which queue, how many jobs, the oldest job's age.
2. Read the error recorded with the job (no personal data is in it, only IDs).
3. Find the trace by its trace ID in Tempo to see where it failed.

## Common causes

| Cause | Fix |
| --- | --- |
| A dependency was down longer than the retries | Once it is healthy, move the jobs back to the main queue |
| Bad input (a corrupt file, an invalid import row) | Mark the job failed for good; tell the person through the owning service |
| A bug | Fix and deploy, then move the jobs back |

## Moving jobs back

Use the admin script in `scripts/` (Go) to move jobs from `<job>.dlq` to `<job>` in batches of 100, watching the error rate. Jobs are idempotent, so a retry is safe.

## Record

Add a note to the incident or ticket with the queue, the count, the cause and the action.

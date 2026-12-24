# Runbooks

Step-by-step guides for operating Bibliotheca. Each service gets a runbook before its first production deploy, using the template below.

| Runbook | Covers |
| --- | --- |
| [incident-response.md](incident-response.md) | How to run any incident |
| [dead-letter-queue.md](dead-letter-queue.md) | Jobs that failed every retry |
| [payment-webhooks.md](payment-webhooks.md) | Payments stuck as pending |
| `services/<name>.md` | One per service (to be written with each service) |

## Template

```markdown
# <service> runbook

## What it does and who owns it
## Dashboards and alerts (links)
## Dependencies (what breaks if they fail)
## Common alerts and what to do
### <alert name>
- What it means
- How to check (queries, dashboards)
- How to fix
- When to escalate
## Deploy and roll back
## Data fixes (with the audit note to record)
```

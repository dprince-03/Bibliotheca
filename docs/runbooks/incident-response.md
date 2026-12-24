# Incident response

## Severity

| Level | Meaning | Examples | Response |
| --- | --- | --- | --- |
| SEV1 | Core journey down for many people, money or data at risk | Nobody can sign in; payments double-charged; data leak | Page immediately; update every 30 minutes |
| SEV2 | Core journey degraded or down for some tenants | Desk lending slow for one region; one library can't import | Respond within 30 minutes |
| SEV3 | Non-core feature broken | Dashboards stale; review posting fails | Next working day |

## Steps

1. **Acknowledge** the alert and open an incident channel named `inc-<date>-<short-name>`.
2. **Assign roles:** an incident lead (decides), a fixer (investigates), a communicator (updates people).
3. **Stabilise first:** roll back the last deploy, turn off the feature flag, scale up, or fail over. Find the root cause later.
4. **Communicate:** status page for SEV1 and SEV2; tell affected libraries and schools what still works (for example, downloaded books).
5. **Resolve** and confirm with the dashboards.
6. **Write a post-incident review** within 5 working days: timeline, impact, root cause, what went well, actions with owners. No blame.

## Data incidents

If personal data may have leaked:

1. Treat it as SEV1.
2. Preserve evidence (logs, audit records); don't delete anything.
3. Tell the owner and the data protection lead at once.
4. Follow the breach notification rules of the launch country (deadlines can be short, for example 72 hours under several data protection laws).

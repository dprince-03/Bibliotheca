# Payments stuck as pending

Orders stay `pending` because `payments` didn't get or couldn't process the provider's webhook.

## Check

1. Payments dashboard: webhook rate, signature failures, processing errors.
2. Provider dashboard: were webhooks sent? What responses did they get?
3. `payments` logs by trace ID for the affected checkouts.

## Causes and fixes

| Cause | Fix |
| --- | --- |
| Webhook endpoint unreachable | Fix routing; ask the provider to resend, or use their event list API |
| Signature verification failing | Check the webhook secret matches the provider's; rotate if needed |
| Processing error | Fix and redeploy; events are idempotent, so resending is safe |

## Reconcile

Run the reconciliation job: it asks the provider for every payment in the window and updates any that are `succeeded` or `failed` at the provider but `pending` with us. Never mark a payment paid by hand without the provider's confirmation; record any manual action in `audit`.

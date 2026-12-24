# Template: a feature in the web app

Example: the library desk's lend and return screen in `clients/web` (client-rendered, see `coding-conventions` → `references/react-nextjs.md`).

```
clients/web/src/
  app/(library)/desk/page.js              thin route: renders the feature screen
  features/library/desk/
    DeskScreen.js                         layout: scan field, member panel, last action
    ScanField.js                          always-focused input; Enter ends a scan; announces results
    useLend.js                            TanStack Query mutation via the generated client
    useUndoLastAction.js                  undo within 2 minutes (proposed)
    deskStates.js                         idle, member found, lending, paused (offline), error
    DeskScreen.test.js                    Vitest + Testing Library: every state, keyboard only
  lib/api/generated/                      generated from contracts/openapi; never edited
```

## Mutation shape

```js
/**
 * Lends a copy at the desk.
 * @returns {import('@tanstack/react-query').UseMutationResult}
 */
export function useLend() {
  return useMutation({
    mutationFn: ({ cardToken, copyBarcode, branchId, idempotencyKey }) =>
      api.loans.create(
        { card_token: cardToken, copy_barcode: copyBarcode, branch_id: branchId },
        { headers: { 'Idempotency-Key': idempotencyKey } },
      ),
  });
}
```

- Create the idempotency key once per scan (UUIDv7) and reuse it on retry, so a double scan never makes two loans.
- Map problem-details `code` values to translated messages; never show raw errors.
- When offline, the desk shows the paused state and does not queue loans (decided for R1).
- Authorisation is enforced by the services; the client only hides what the role can't use.

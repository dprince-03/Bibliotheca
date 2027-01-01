# Personal data in auth

Every personal field this service stores, and how the erasure worker removes it after the 30-day wait (`users.erasure.requested.v1`). See docs/SECURITY_AND_PRIVACY.md.

| Table or collection | Field | Why it is needed | On erasure |
| --- | --- | --- | --- |
| `credentials` | `email` | To sign in, and to send verification and reset links | The row is deleted on `users.account.deleted.v1` (slice 1, piece 3), so the address can be used again |
| `credentials` | `password_hash` | To check the password; Argon2id, never the password | Deleted with the row |
| `sessions` | `account_id`, when it signed in and was last used | To keep the person signed in, and to list their sessions | Deleted on `users.account.deleted.v1`, with their refresh tokens |
| `sign_in_failures` | The SHA-256 of an address or an account ID, and failure counts | To slow down guessing of passwords and two-step codes | Deleted when a guess is right, and by an hourly clean-up once it no longer counts |
| `trusted_devices` | The account ID and the hash of a device's token; nothing about the device | To skip the code on a device the person chose | After 30 days, a password reset, "sign out everywhere else" or turning two-step off; or with the credentials (foreign key cascade) |
| `message_counts` | The account ID, and how many emails of each type were sent lately | To stop anyone flooding a mailbox | Deleted with the credentials (foreign key cascade) |
| `mfa_factors`, `backup_codes`, `mfa_challenges` | The authenticator secret (sealed, ADR 0021) and hashes | Two-step sign-in | Deleted with the credentials (foreign key cascade) |
| `sessions` | `device_name`, which the person's app sets and may hold their name ("Dana's phone") | The list of sessions (ACC-06) | Deleted with the account's sessions on `users.account.deleted.v1` |
| `role_grants` | Which tenants a person holds roles in (IDs and role codes) | Roles in tokens (ACC-10) | Ended on `users.role.revoked.v1` and removed 90 days later; all removed on `users.account.deleted.v1` |
| `password_resets` | Hashes of reset tokens | Password reset | Deleted with the credentials (foreign key cascade) |
| `email_verifications` | `account_id` and the token's hash | To verify the address; the hash opens nothing on its own | Deleted with the account's credentials (foreign key cascade) |

Not stored: passwords, link tokens, IP addresses. A message `notification` does not accept is logged with the account ID only. The dev mailbox keeps the last link per address in memory, and only where `AUTH_DEV_MAILBOX=true` (a developer's machine).

# 0021. auth keeps its keys and secrets encrypted in its own database

- Status: Accepted
- Date: 2026-12-29

## Context

`auth` signs access tokens with private keys that rotate every 90 days (docs/SECURITY_AND_PRIVACY.md). It also stores authenticator app secrets for two-step sign-in, which must be encrypted field by field. The secrets manager and the cloud provider are not chosen yet (open question 16), so there is no KMS to keep keys in.

## Decision

Chosen by the project owner on 2026-12-29.

- Signing keys and authenticator secrets are stored in `auth`'s PostgreSQL database, encrypted with AES-256-GCM.
- One master key encrypts them. It comes from the environment (`AUTH_MASTER_KEY`, from a Kubernetes Secret) and is never stored in the database, in Git or in an image.
- Each encrypted value is bound to its row, so a value copied to another row does not decrypt. Each value starts with a version byte, so a new master key can be added later without re-encrypting at once.
- `auth` rotates signing keys itself, on every replica, with a PostgreSQL advisory lock so only one replica changes keys at a time.

## Consequences

- Rotation needs no person and no job outside the service.
- Anyone with both the database and the master key can sign tokens. The master key must be kept apart from database backups.
- When a secrets manager or KMS is chosen, only the master key moves there. Stored values do not change.
- Losing the master key loses the signing keys (new ones are made at once; people sign in again) and every authenticator secret (people set up two-step sign-in again). The master key must be backed up with the other platform secrets.

## Alternatives considered

- Signing keys in Kubernetes Secrets only: simpler code, but rotating every 90 days becomes a task for a person or an extra job, and every replica must restart to pick up a key.
- A KMS signs the tokens: the strongest, but no cloud provider is chosen, and a remote call on every sign-in adds delay.

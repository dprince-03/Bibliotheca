# 0024. Services get tokens from auth with their own secret

- Status: Accepted
- Date: 2027-01-01

## Context

A call to `/v1/internal/**` needs a service token signed by `auth` (docs/API.md). `auth` signs its own. Any other service needs a way to prove who it is before `auth` gives it one. The first is `notification`, which asks `auth` for a person's email address (ADR 0023).

## Decision

Chosen by the project owner on 2027-01-01, over Kubernetes service-account tokens.

- Each calling service has its own secret: 32 random bytes, kept in its Secret and never in Git.
- It sends its name and secret to `POST /v1/internal/service-tokens` and names the service it wants to call. `auth` answers with a token that lasts one minute and opens that service only.

The details below are proposed:

- `auth` holds only the SHA-256 hash of each secret, and a list of the services each caller may call. Both are settings.
- `auth` accepts two secrets per service at once. To replace one: add the new hash to `auth`, give the service the new secret, then remove the old hash.
- A service does not start without its secret. `auth` gives no token to a service that has no hash.

## Consequences

- It works the same on a laptop, in tests and in any cluster.
- There is one secret per calling service to make, store and replace. A stolen one works until its hash is removed, for the services on that caller's list only.
- Services depend on `auth` for internal calls. A token is used again for 30 seconds, and callers retry.
- The secret crosses the network, so mutual TLS or TLS inside the cluster is needed before staging (docs/API.md).

## Alternatives considered

- Kubernetes service-account tokens: no secrets to store, and the cluster replaces them by itself. It needs the cluster, so local runs and tests need a stand-in.
- One secret shared by every service: simpler, but one leak opens everything, and no call shows who made it.

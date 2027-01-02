# 0026. Platform staff work through the admin gateway only

- Status: Proposed
- Date: 2027-01-02

## Context

ADR 0017 puts the staff admin behind its own gateway, with an IP allowlist. The public gateway serves the same services and accepts the same tokens. If it also let platform staff through, a stolen staff token would work from anywhere, and the allowlist would protect nothing.

## Decision

- The admin gateway is a second Envoy deployment, from the same image as the public one, with its own configuration (`services/gateway/admin.yaml`) and domain.
- It routes only the paths staff need. Past sign-in, it lets through only tokens for the platform's own organisation.
- It lets in only the addresses listed for its environment. With no list it does not start, and the default list lets no one in.
- The public gateway refuses a token for the platform's organisation, except to switch back, renew or sign out. It has no route to the audit log.
- Services still check the role on every call.

## Consequences

- A stolen staff token opens nothing from outside the allowed addresses.
- Someone who works for the platform and also reads switches back to reader in the public app.
- Every new staff path needs a route in `admin.yaml`.
- Envoy files cannot include one another, so the shared parts are copied. A test fails when the copies differ.
- Behind a load balancer, `xff_num_trusted_hops` must be right, or every caller is refused.

## Alternatives considered

- One gateway with two domains: one mistake in a route would open staff paths to everyone.
- An allowlist at the load balancer only: the provider is not chosen, and the public gateway would still take staff tokens. It can be added as a second layer.

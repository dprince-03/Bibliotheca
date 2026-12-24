# 0016. Envoy as the gateway

- Status: Proposed
- Date: 2026-12-14

## Context

Every client request needs routing, TLS, JWT checks, rate limits and trace start.

## Decision

Start with Envoy (configuration, with Redis-backed rate limits). Build a Rust gateway on Pingora only if Envoy proves too slow.

## Consequences

- No gateway code to maintain at first.
- The gateway is never the only access check; services check again.

## Alternatives considered

- Spring Cloud Gateway: another Java service on the hot path.
- A Rust gateway from the start: effort without proven need.

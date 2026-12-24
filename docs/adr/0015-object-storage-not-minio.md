# 0015. Object storage without MinIO

- Status: Proposed (self-hosted S3-compatible storage decided 2026-12-10; the server is open)
- Date: 2026-12-14

## Context

Files live in a self-hosted, S3-compatible bucket (decided). MinIO was the usual choice, but its community edition stopped publishing binaries and images in October 2025, entered maintenance mode in December 2025, and its repository was archived in February 2026.

## Decision

Do not use MinIO community edition. Choose between SeaweedFS and Ceph RGW (or a cloud provider's managed object storage if that is cheaper to run). Services only use the S3 API, so the choice can change.

## Consequences

- No vendor-specific features in code; only the S3 API.
- Evaluate both options with a small load test before release 1.

## Alternatives considered

- MinIO built from source: no maintained upstream; rejected.

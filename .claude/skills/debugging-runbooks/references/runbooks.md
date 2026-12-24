# Runbooks

## Table of contents
1. Sudden spike in 500 errors
2. Slow API / high latency
3. Database connection exhaustion
4. Memory leak / OOM kills
5. Failed deployment / app won't start
6. CORS errors in browser
7. Auth failures (401/403, token issues)
8. Webhooks not processing
9. Redis / queue problems
10. Gateway (Envoy) 502/503/504
11. Docker build failures
12. Mobile app API failures
13. Emails not delivered
14. Kafka consumer lag and outbox backlog

---

## 1. Sudden spike in 500 errors
1. Check if it coincides with a deploy → **rollback first** if yes.
2. Error tracker (Sentry) → group by error type; check top stack trace.
3. Logs filtered by `level=error`, last 30 min; check dependency errors (DB, Redis, third-party).
4. Check DB/Redis health and connection counts.
5. Check config/env changes and expired credentials/certificates.
6. Fix, deploy, monitor error rate back to baseline.

## 2. Slow API / high latency
1. Identify which endpoints (APM/metrics p95/p99).
2. Check DB: `pg_stat_statements` top by total time; `EXPLAIN ANALYZE` slow queries; look for sequential scans and missing indexes.
3. Look for N+1 queries (many similar queries per request).
4. Check external API calls without timeouts.
5. Check CPU and memory saturation, JVM garbage-collection pauses and thread or virtual-thread pinning (Java), and Tokio task backlog (Rust).
5a. Find the slow span in Tempo by trace ID: is the time in this service, a downstream call (2-second timeout, circuit breaker open?) or the database?
6. Check cache hit rate.
7. Fix: index, batch queries, add caching, add timeouts, paginate.

## 3. Database connection exhaustion
Symptoms: `too many connections`, `remaining connection slots are reserved`, timeouts acquiring connections.
1. `SELECT state, count(*) FROM pg_stat_activity GROUP BY state;`
2. Look for many `idle in transaction` → code not committing/rolling back or not releasing connections.
3. Total pool size × instances must be < DB `max_connections` (minus reserve).
4. Long-running queries: `SELECT pid, now()-query_start, query FROM pg_stat_activity WHERE state='active' ORDER BY 2 DESC;`
5. Fix leaks (always release/defer close), reduce pool size, add PgBouncer, set `idle_in_transaction_session_timeout` and `statement_timeout`.

## 4. Memory leak / OOM kills
1. Confirm via container metrics: memory climbs steadily until restart.
2. Java: heap dump (`jcmd <pid> GC.heap_dump`) or Java Flight Recorder; common causes: unbounded caches, large result sets loaded whole, consumers buffering batches. Check `-XX:MaxRAMPercentage` against the pod's memory limit.
3. Rust: unbounded channels or queues, files read whole into memory (stream uploads and EPUBs instead).
3a. Mobile: Android Studio memory profiler; large covers decoded at full size.
4. Fix and add memory alerting.

## 5. Failed deployment / app won't start
1. Read build logs, then runtime logs from the first line after start.
2. Common: missing env var, wrong `PORT` binding (must listen on `0.0.0.0` and platform `PORT`), failed migration, health check path wrong/slow, out-of-memory during build.
3. Run the same image locally with prod-like env.
4. Roll back to last good release while fixing.

## 6. CORS errors in browser
1. Read the exact console message (missing header, origin not allowed, credentials issue, preflight failed).
2. Confirm the API is reachable at all (a 500/404 on preflight looks like CORS).
3. Server must return `Access-Control-Allow-Origin` exactly matching the frontend origin (scheme + host + port) — not `*` when using credentials.
4. Preflight `OPTIONS` must be handled before auth middleware.
5. With cookies: `credentials: 'include'` on fetch + `Access-Control-Allow-Credentials: true` + `SameSite=None; Secure` cookies for cross-site.
6. Check Nginx/CDN isn't stripping or duplicating headers.

## 7. Auth failures
1. 401 vs 403: unauthenticated vs unauthorized.
2. Decode JWT (locally, never paste prod tokens into websites): check `exp`, `iss`, `aud`, clock skew.
3. Signing secret/key mismatch between services or environments.
4. Cookie not sent: domain/path/SameSite/Secure mismatch, or HTTP vs HTTPS.
5. Refresh flow: rotation reuse detection may have revoked the session family.
6. Proxies stripping `Authorization` header.

## 8. Webhooks not processing
1. Provider dashboard: delivery attempts and response codes.
2. Endpoint reachable publicly? Correct URL per environment?
3. Signature verification failing: using raw body (not parsed JSON) for HMAC? Correct secret per environment?
4. Handler timing out: respond 2xx fast, process async.
5. Duplicate processing: dedupe by event ID.
6. Replay failed events from provider dashboard after fix.

## 9. Redis / queue problems
1. `redis-cli INFO` — memory, evictions, connected clients; `SLOWLOG GET`.
2. Evictions → maxmemory too low or missing TTLs.
3. Queue backlog growing → workers down, slow, or crashing; check dead-letter queue.
4. Jobs failing repeatedly → poison message; move to DLQ and inspect payload.

## 10. Gateway (Envoy) 502/503/504
- 502 or 503 with `no healthy upstream`: the service's pods are not ready → check `/readyz`, recent deploys, and `kubectl get pods`.
- 504: upstream too slow → find the slow route and trace; raise route timeouts only after fixing the root cause.
- 401 at the gateway for every request: JWKS fetch from `auth` failing or keys rotated → check the gateway's JWT filter and `auth`'s JWKS endpoint.
- 429 spikes: rate limits per account or tenant (Redis) → check whether one tenant's import or a client retry loop is the cause.
- Envoy access logs and admin stats (`/stats`, `/clusters`) show upstream health and response flags (`UH`, `UF`, `UT`).

## 11. Docker build failures
- Cache issues: `--no-cache` to confirm.
- Native module builds failing on Alpine → install build deps or use `-slim` image.
- `COPY` failing → path not in build context or excluded by `.dockerignore`.
- Architecture mismatch (ARM Mac vs AMD64 server) → `--platform linux/amd64`.

## 12. Mobile app API failures
1. Same request works from Postman? Then client-side issue.
2. Android: cleartext blocked (HTTP), emulator localhost is `10.0.2.2`.
3. iOS: ATS blocking non-HTTPS.
4. Certificate pinning mismatch after cert rotation.
5. Old app versions calling removed endpoints → version-gate and force-update.

## 13. Emails not delivered
14. Kafka consumer lag and outbox backlog
1. Provider logs: accepted, bounced, deferred, spam complaints.
2. SPF/DKIM/DMARC alignment (MXToolbox).
3. Sending from unverified domain/sender.
4. Sandbox or test mode at the provider (Resend) restricting recipients.
5. `email.delivery.failed.v1` events and `notification` preferences (quiet hours, turned-off channels) before blaming the provider.

## 14. Kafka consumer lag and outbox backlog
1. Queue dashboard: consumer lag per group and topic; `outbox` rows with `published_at is null` and their age.
2. Lag growing: consumer crashing on one event (poison message) or too slow → check logs by trace ID; consumers are idempotent, so a restart is safe.
3. Outbox backlog: the relay is down or can't reach Kafka → check the relay and broker health. Nothing is lost; events publish when it recovers.
4. RabbitMQ jobs: see `docs/runbooks/dead-letter-queue.md`.

# Docker

## Images

- Multi-stage builds; the final stage is minimal (a JRE or distroless image for Java, distroless or `scratch` for Rust).
- Non-root `USER`; pin base images by tag and, in CI, by digest.
- Copy dependency manifests first for layer caching.
- `.dockerignore`: `.git`, `node_modules`, `build`, `target`, `.env*`, `coverage`, `*.log`.
- No secrets in `ARG` or `ENV`; use BuildKit `--secret` for private registries.
- Rely on Kubernetes probes rather than `HEALTHCHECK`.

Templates: `assets/Dockerfile.java` (services), `assets/Dockerfile.rust` (workers, `search`), `assets/Dockerfile.nextjs` (`marketing`, `admin`).

The web app (`clients/web`) builds to static files for the Tauri desktop app; serve that build from the CDN or a small static server rather than `next start`.

## Local development

- Each developer runs one service plus its dependencies with Compose (`assets/docker-compose.dev.yml`), seeded by the Go scripts in `scripts/`.
- Include only what the service uses: PostgreSQL (PostGIS for `library`), MongoDB, Redis, Kafka, RabbitMQ, an S3-compatible store, and the OpenTelemetry Collector.
- Bind ports to `127.0.0.1`; dev-only passwords; healthchecks with `depends_on: condition: service_healthy`.
- Target: a new developer runs a service locally in under 30 minutes with `make dev`.

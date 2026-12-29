# scripts

Developer tools in Go: seed data, codegen helpers, checks (docs/PROJECT_STRUCTURE.md). They use the public APIs only and never touch a service's database.

| Command | Does |
| --- | --- |
| `cmd/seed` | Fills a local or staging environment with made-up demo data. A shell for now: it checks the gateway is up |
| `cmd/devauth` | Stands in for `auth` on the local cluster: makes the local signing key, prints its key set, and signs tokens (`devauth token -roles audit.read`). Local only |
| `cmd/contractcheck` | Checks event and job names in `contracts/`, `docs/EVENTS_AND_JOBS.md` and service code, and that the gateway routes every public OpenAPI path to its owner (`make -C contracts names`) |
| `cmd/smoke` | Checks slice 0 end to end on the local cluster (`deploy/local/README.md`) |

`internal/api` is the small API client the tools share.

## Run it

- `make dev`: run the seed tool against `BIBLIOTHECA_API_URL` (default `http://127.0.0.1:8080/v1`)
- `make test`, `make lint` (gofmt, go vet), `make build` (into `bin/`, ignored by Git)

# scripts

Developer tools in Go: seed data, codegen helpers, checks (docs/PROJECT_STRUCTURE.md). They use the public APIs only and never touch a service's database.

| Command | Does |
| --- | --- |
| `cmd/seed` | Fills a local or staging environment with made-up demo data. A shell for now: it checks the gateway is up |

`internal/api` is the small API client the tools share.

## Run it

- `make dev`: run the seed tool against `BIBLIOTHECA_API_URL` (default `http://127.0.0.1:8080/v1`)
- `make test`, `make lint` (gofmt, go vet), `make build` (into `bin/`, ignored by Git)

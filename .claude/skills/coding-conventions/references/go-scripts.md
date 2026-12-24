# Go (scripts only)

Go is used only in `scripts/`: developer tools, seed data and code-generation helpers. No service is written in Go.

## Style

- gofmt, go vet, golangci-lint.
- Wrap errors with `%w`; no panics in normal flow.
- Each script prints a short usage message and exits non-zero on failure.
- Seed scripts create generated data only, never copies of production personal data. They create a library, a school with classes, an author with books, and readers with each role (`docs/TESTING.md`).
- Scripts talk to services through their APIs, never by writing to a service's database directly. Each service owns its data, seed data included.

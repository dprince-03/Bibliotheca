# Rust, Python and Go testing

## Rust (search, file and import workers, desktop)

- Unit tests beside the code; integration tests in `tests/`. `cargo test` in CI with `clippy -D warnings`.
- Workers: the same job twice does nothing new; bad input goes to the retry path, then the dead-letter queue.
- File checks: a fixture set of good and bad files (wrong type behind a correct extension, oversized, broken EPUB, malware test file).
- Imports: bad rows are reported one by one and good rows are imported.
- Search: index fixtures, then check grouping by ISBN and filters.

## Python (recommendations, translations)

- pytest, with type checking in CI.
- Recommendations always carry a reason; paid placements are labelled; children's accounts get age-appropriate results only.
- Translations refuse works without the rights holder's permission (unless public domain or openly licensed).

## Go (scripts)

- `go test ./...` with table-driven tests; golangci-lint in CI.
- Seed scripts are idempotent: running twice doesn't duplicate data.

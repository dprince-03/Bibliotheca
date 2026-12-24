.PHONY: dev test lint build

dev:
	go run ./cmd/seed

test:
	go test ./...

lint:
	@test -z "$$(gofmt -l .)" || { gofmt -l .; exit 1; }
	go vet ./...

build:
	go build -o bin/ ./cmd/...

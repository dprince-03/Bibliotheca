// Command seed fills a local or staging environment with made-up demo data
// through the public APIs. It never runs against production.
//
//	go run ./cmd/seed -api http://127.0.0.1:8080/v1
package main

import (
	"context"
	"flag"
	"fmt"
	"log/slog"
	"os"
	"time"

	"bibliotheca/scripts/internal/api"
)

func main() {
	base := flag.String("api", envOr("BIBLIOTHECA_API_URL", "http://127.0.0.1:8080/v1"), "API base URL, ending in /v1")
	flag.Parse()

	if err := run(*base); err != nil {
		slog.Error("seed failed", "error", err)
		os.Exit(1)
	}
}

func run(base string) error {
	client, err := api.New(base)
	if err != nil {
		return err
	}
	ctx, cancel := context.WithTimeout(context.Background(), 30*time.Second)
	defer cancel()
	if err := client.Healthy(ctx); err != nil {
		return err
	}
	// The data to create (libraries, books, readers) follows the first real APIs.
	fmt.Println("gateway is up; nothing to seed yet")
	return nil
}

func envOr(key, fallback string) string {
	if v := os.Getenv(key); v != "" {
		return v
	}
	return fallback
}

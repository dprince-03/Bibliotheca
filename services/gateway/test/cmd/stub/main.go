// Command stub runs a stand-in service for the gateway tests.
package main

import (
	"log"
	"net/http"
	"os"
	"time"

	"bibliotheca/gateway-test/stub"
)

func main() {
	name := os.Getenv("SERVICE_NAME")
	if name == "" {
		log.Fatal("SERVICE_NAME is not set")
	}
	srv := &http.Server{Addr: ":8080", Handler: stub.Handler(name, nil), ReadHeaderTimeout: 5 * time.Second}
	log.Fatal(srv.ListenAndServe())
}

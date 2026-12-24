package api

import (
	"context"
	"net/http"
	"net/http/httptest"
	"testing"
)

func TestNewRejectsUnversionedOrOddURLs(t *testing.T) {
	for _, base := range []string{"ftp://x/v1", "http://127.0.0.1:8080", "::"} {
		if _, err := New(base); err == nil {
			t.Errorf("New(%q) = nil error, want an error", base)
		}
	}
}

func TestURLJoinsResources(t *testing.T) {
	c, err := New("http://127.0.0.1:8080/v1/")
	if err != nil {
		t.Fatal(err)
	}
	if got, want := c.URL("/libraries"), "http://127.0.0.1:8080/v1/libraries"; got != want {
		t.Errorf("URL = %q, want %q", got, want)
	}
}

func TestHealthyCallsTheGatewayRoot(t *testing.T) {
	srv := httptest.NewServer(http.HandlerFunc(func(w http.ResponseWriter, r *http.Request) {
		if r.URL.Path != "/healthz" {
			w.WriteHeader(http.StatusNotFound)
		}
	}))
	defer srv.Close()
	c, err := New(srv.URL + "/v1")
	if err != nil {
		t.Fatal(err)
	}
	if err := c.Healthy(context.Background()); err != nil {
		t.Errorf("Healthy = %v, want nil", err)
	}
}

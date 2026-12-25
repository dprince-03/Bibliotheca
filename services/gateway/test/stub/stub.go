// Package stub stands in for the services behind the gateway in tests. It
// echoes what reached it, so a test can see what the gateway forwarded.
package stub

import (
	"encoding/json"
	"net/http"
)

// Echo is what the stub saw.
type Echo struct {
	Service string              `json:"service"`
	Method  string              `json:"method"`
	Path    string              `json:"path"`
	Headers map[string][]string `json:"headers"`
}

// Handler answers every request with an Echo. If jwks is not nil, it also
// serves the key set at /v1/jwks, as auth will.
func Handler(service string, jwks []byte) http.Handler {
	mux := http.NewServeMux()
	if jwks != nil {
		mux.HandleFunc("GET /v1/jwks", func(w http.ResponseWriter, _ *http.Request) {
			w.Header().Set("Content-Type", "application/json")
			_, _ = w.Write(jwks)
		})
	}
	mux.HandleFunc("/", func(w http.ResponseWriter, r *http.Request) {
		w.Header().Set("Content-Type", "application/json")
		_ = json.NewEncoder(w).Encode(Echo{
			Service: service,
			Method:  r.Method,
			Path:    r.URL.RequestURI(),
			Headers: r.Header,
		})
	})
	return mux
}

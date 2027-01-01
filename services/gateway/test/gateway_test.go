// Tests for envoy.yaml, run against a real Envoy, rate-limit service and Redis
// by run.sh. This process also plays auth: it serves the key set the gateway
// checks tokens with, and signs test tokens.
package gateway_test

import (
	"crypto"
	"crypto/rand"
	"crypto/rsa"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"fmt"
	"math/big"
	"net"
	"net/http"
	"os"
	"strconv"
	"strings"
	"testing"
	"time"

	"bibliotheca/gateway-test/stub"
)

var (
	gateway = envOr("GATEWAY_URL", "http://envoy:8080")
	admin   = envOr("ADMIN_URL", "http://admin:8080")
	key     *rsa.PrivateKey
)

func TestMain(m *testing.M) {
	var err error
	key, err = rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		fmt.Println("generate key:", err)
		os.Exit(1)
	}
	ln, err := net.Listen("tcp", ":8080")
	if err != nil {
		fmt.Println("listen:", err)
		os.Exit(1)
	}
	srv := &http.Server{Handler: stub.Handler("auth", jwks(&key.PublicKey, "test")), ReadHeaderTimeout: 5 * time.Second}
	go func() { _ = srv.Serve(ln) }()

	// Envoy fetches the key set in the background, so wait until a signed
	// request gets through.
	if err := waitFor(60*time.Second, func() bool {
		resp, err := get("/v1/search", map[string]string{"Authorization": "Bearer " + token(key, claims("ready", ""))})
		if err != nil {
			return false
		}
		resp.Body.Close()
		return resp.StatusCode == http.StatusOK && adminReady()
	}); err != nil {
		fmt.Println("gateway not ready:", err)
		os.Exit(1)
	}
	os.Exit(m.Run())
}

func TestHealth(t *testing.T) {
	for _, path := range []string{"/healthz", "/readyz"} {
		resp := mustGet(t, path, nil)
		resp.Body.Close()
		if resp.StatusCode != http.StatusOK {
			t.Errorf("%s: status %d, want 200", path, resp.StatusCode)
		}
	}
}

func TestRoutesToTheOwningService(t *testing.T) {
	echo := mustEcho(t, "/v1/search?q=dune", nil)
	if echo.Service != "search" || echo.Path != "/v1/search?q=dune" {
		t.Errorf("reached %q at %q, want search at /v1/search?q=dune", echo.Service, echo.Path)
	}
}

func TestUnknownPathIsAProblem(t *testing.T) {
	assertProblem(t, mustGet(t, "/v1/no-such-thing?email=someone@example.com", nil), 404, "NOT_FOUND", "/v1/no-such-thing")
}

// Services refuse such paths too, but the gateway must not lean on that.
func TestCleansOrRefusesOddPaths(t *testing.T) {
	for path, want := range map[string]int{
		"/v1/search/../internal/service-tokens":     404,
		"/v1/search/%2e%2e/internal/service-tokens": 404,
		"/v1//internal/service-tokens":              404,
		"/v1/search/..%2finternal":                  400,
		"/v1/search/..%5cinternal":                  400,
		"/v1/search;/../internal":                   404,
		"/v1/search/%00":                            400,
		"/v1/search/a;b":                            400,
		"/v1/search/a%3Bb":                          400,
		"/v1/search/a%0ab":                          400,
		"/v1/search/%252e%252e/internal":            400,
	} {
		resp := mustGet(t, path, nil)
		if resp.StatusCode != want || resp.Header.Get("Content-Type") != "application/problem+json" {
			t.Errorf("%s: got %d %s, want %d as a problem", path, resp.StatusCode, resp.Header.Get("Content-Type"), want)
		}
	}
}

func TestInternalPathsAreNotRouted(t *testing.T) {
	for _, path := range []string{"/v1/internal/service-tokens", "/v1/internal/account-messages"} {
		assertProblem(t, mustGet(t, path, nil), 404, "NOT_FOUND", path)
	}
}

func TestRefusesALargeBody(t *testing.T) {
	post := func(size int) *http.Response {
		resp, err := http.Post(gateway+"/v1/search", "application/json", strings.NewReader(strings.Repeat("a", size)))
		if err != nil {
			t.Fatal(err)
		}
		return resp
	}
	for _, size := range []int{300 << 10, 900 << 10, 5 << 20} {
		assertProblem(t, post(size), 413, "PAYLOAD_TOO_LARGE", "/v1/search")
	}
	resp := post(200 << 10)
	resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		t.Errorf("200 KB: status %d, want 200", resp.StatusCode)
	}
}

func TestUnavailableServiceIsAProblem(t *testing.T) {
	// No books service runs in the test, so its address does not resolve.
	assertProblem(t, mustGet(t, "/v1/books", nil), 503, "SERVICE_UNAVAILABLE", "/v1/books")
}

func TestStartsANewTrace(t *testing.T) {
	const clientTrace = "4bf92f3577b34da6a3ce929d0e0e4736"
	echo := mustEcho(t, "/v1/search", map[string]string{
		"traceparent": "00-" + clientTrace + "-00f067aa0ba902b7-01",
		"tracestate":  "vendor=client",
		"baggage":     "account=someone",
	})
	tp := header(echo, "traceparent")
	if tp == "" {
		t.Fatal("no traceparent reached the service")
	}
	if strings.Contains(tp, clientTrace) {
		t.Errorf("the client chose the trace: %s", tp)
	}
	for _, h := range []string{"tracestate", "baggage"} {
		if v := header(echo, h); v != "" {
			t.Errorf("%s from the client reached the service: %q", h, v)
		}
	}
}

func TestDropsClaimHeadersFromClients(t *testing.T) {
	echo := mustEcho(t, "/v1/search", map[string]string{"x-account-id": "forged", "x-tenant-id": "forged"})
	for _, h := range []string{"x-account-id", "x-tenant-id"} {
		if v := header(echo, h); v != "" {
			t.Errorf("forged %s reached the service: %q", h, v)
		}
	}
}

func TestForwardsVerifiedClaims(t *testing.T) {
	tok := token(key, claims("account-1", "tenant-1"))
	echo := mustEcho(t, "/v1/search", map[string]string{
		"Authorization": "Bearer " + tok,
		"x-account-id":  "forged",
	})
	if got := echo.Headers["X-Account-Id"]; len(got) != 1 || got[0] != "account-1" {
		t.Errorf("x-account-id = %v, want [account-1]", got)
	}
	if got := header(echo, "x-tenant-id"); got != "tenant-1" {
		t.Errorf("x-tenant-id = %q, want tenant-1", got)
	}
	if got := header(echo, "authorization"); got != "Bearer "+tok {
		t.Error("the token was not passed on, so the service cannot check it again")
	}
}

func TestRefusesBadTokens(t *testing.T) {
	other, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatal(err)
	}
	expired := claims("account-1", "")
	// Envoy allows 60 seconds of clock skew.
	expired["exp"] = time.Now().Add(-5 * time.Minute).Unix()
	// What auth gives a service to call notification with (ADR 0024).
	internal := claims("auth", "")
	internal["aud"] = "notification"
	noAudience := claims("account-1", "")
	delete(noAudience, "aud")
	for name, tok := range map[string]string{
		"not a token": "not-a-token",
		"expired":     token(key, expired),
		"wrong key":   token(other, claims("account-1", "")),
		"a service's": token(key, internal),
		"no audience": token(key, noAudience),
	} {
		t.Run(name, func(t *testing.T) {
			assertProblem(t, mustGet(t, "/v1/search", map[string]string{"Authorization": "Bearer " + tok}), 401, "UNAUTHENTICATED", "/v1/search")
		})
	}
}

// The rate-limit tests run last among the tests that need the limiter: they
// use up this address's signed-out allowance.
func TestRateLimitsSignedOutRequestsPerAddress(t *testing.T) {
	assertLimited(t, nil)
}

func TestRateLimitsSignedInRequestsPerAccount(t *testing.T) {
	headers := map[string]string{"Authorization": "Bearer " + token(key, claims("account-limited", ""))}
	// The signed-out allowance for this address is used up; an account has its own.
	resp := mustGet(t, "/v1/search", headers)
	resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("signed in after the address was limited: status %d, want 200", resp.StatusCode)
	}
	assertLimited(t, headers)
}

// Run by run.sh after it stops the rate-limit service.
func TestFailOpenWhenTheLimiterIsDown(t *testing.T) {
	if os.Getenv("RATELIMIT_DOWN") != "1" {
		t.Skip("run.sh runs this after stopping the rate-limit service")
	}
	resp := mustGet(t, "/v1/search", nil)
	resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		t.Errorf("status %d with the limiter down, want 200", resp.StatusCode)
	}
}

// assertLimited sends requests until the gateway refuses one. The limit is
// 600 a minute; a minute can roll over mid-loop, so allow two windows.
func assertLimited(t *testing.T, headers map[string]string) {
	t.Helper()
	sawLimit := false
	for i := 0; i < 1300; i++ {
		resp := mustGet(t, "/v1/search", headers)
		if resp.StatusCode == http.StatusOK {
			if resp.Header.Get("X-RateLimit-Limit") != "" {
				sawLimit = true
			}
			resp.Body.Close()
			continue
		}
		if !sawLimit {
			t.Error("no X-RateLimit-Limit header on allowed requests")
		}
		retry, err := strconv.Atoi(resp.Header.Get("Retry-After"))
		if err != nil || retry < 0 || retry > 60 {
			t.Errorf("Retry-After = %q, want seconds up to 60", resp.Header.Get("Retry-After"))
		}
		assertProblem(t, resp, 429, "RATE_LIMITED", "/v1/search")
		return
	}
	t.Fatal("never rate limited")
}

func assertProblem(t *testing.T, resp *http.Response, status int, code, instance string) {
	t.Helper()
	defer resp.Body.Close()
	if resp.StatusCode != status {
		t.Errorf("status %d, want %d", resp.StatusCode, status)
	}
	if ct := resp.Header.Get("Content-Type"); ct != "application/problem+json" {
		t.Errorf("Content-Type %q, want application/problem+json", ct)
	}
	var p struct {
		Type, Title, Code, Instance, RequestID string
		Status                                 int
	}
	if err := json.NewDecoder(resp.Body).Decode(&p); err != nil {
		t.Fatalf("body is not JSON: %v", err)
	}
	if p.Status != status || p.Code != code || p.Instance != instance || p.Title == "" || p.Type == "" {
		t.Errorf("problem = %+v, want status %d, code %s, instance %s", p, status, code, instance)
	}
	if p.RequestID == "" || p.RequestID != resp.Header.Get("X-Request-Id") {
		t.Errorf("requestId = %q, want the X-Request-Id header %q", p.RequestID, resp.Header.Get("X-Request-Id"))
	}
}

func claims(sub, tenant string) map[string]any {
	c := map[string]any{"sub": sub, "aud": "bibliotheca", "exp": time.Now().Add(10 * time.Minute).Unix()}
	if tenant != "" {
		c["tenant_id"] = tenant
	}
	return c
}

// token signs claims as an RS256 JWT.
func token(k *rsa.PrivateKey, c map[string]any) string {
	enc := base64.RawURLEncoding
	head, _ := json.Marshal(map[string]string{"alg": "RS256", "typ": "JWT", "kid": "test"})
	body, _ := json.Marshal(c)
	signing := enc.EncodeToString(head) + "." + enc.EncodeToString(body)
	sum := sha256.Sum256([]byte(signing))
	sig, err := rsa.SignPKCS1v15(rand.Reader, k, crypto.SHA256, sum[:])
	if err != nil {
		panic(err)
	}
	return signing + "." + enc.EncodeToString(sig)
}

func jwks(pub *rsa.PublicKey, kid string) []byte {
	enc := base64.RawURLEncoding
	b, _ := json.Marshal(map[string]any{"keys": []map[string]string{{
		"kty": "RSA", "alg": "RS256", "use": "sig", "kid": kid,
		"n": enc.EncodeToString(pub.N.Bytes()),
		"e": enc.EncodeToString(big.NewInt(int64(pub.E)).Bytes()),
	}}})
	return b
}

var client = &http.Client{Timeout: 5 * time.Second}

func get(path string, headers map[string]string) (*http.Response, error) {
	return getFrom(gateway, path, headers)
}

func getFrom(base, path string, headers map[string]string) (*http.Response, error) {
	req, err := http.NewRequest(http.MethodGet, base+path, nil)
	if err != nil {
		return nil, err
	}
	for k, v := range headers {
		req.Header.Set(k, v)
	}
	return client.Do(req)
}

func mustGet(t *testing.T, path string, headers map[string]string) *http.Response {
	t.Helper()
	resp, err := get(path, headers)
	if err != nil {
		t.Fatal(err)
	}
	return resp
}

func mustEcho(t *testing.T, path string, headers map[string]string) stub.Echo {
	t.Helper()
	resp := mustGet(t, path, headers)
	defer resp.Body.Close()
	if resp.StatusCode != http.StatusOK {
		t.Fatalf("%s: status %d, want 200", path, resp.StatusCode)
	}
	var e stub.Echo
	if err := json.NewDecoder(resp.Body).Decode(&e); err != nil {
		t.Fatal(err)
	}
	return e
}

func header(e stub.Echo, name string) string {
	return http.Header(e.Headers).Get(name)
}

func waitFor(limit time.Duration, ok func() bool) error {
	deadline := time.Now().Add(limit)
	for time.Now().Before(deadline) {
		if ok() {
			return nil
		}
		time.Sleep(500 * time.Millisecond)
	}
	return fmt.Errorf("still not ready after %s", limit)
}

func envOr(name, fallback string) string {
	if v := os.Getenv(name); v != "" {
		return v
	}
	return fallback
}

package contracts

import (
	"reflect"
	"strings"
	"testing"
)

const envoy = `
                      routes:
                        - match: { path: "/healthz" }
                          direct_response: { status: 200 }
                        - match: { path_separated_prefix: "/v1/me/roles" }
                          route: { cluster: auth, timeout: 2s }
                        - match: { path_separated_prefix: "/v1/me" }
                          route: { cluster: users, timeout: 2s }
                        - match: { path_separated_prefix: "/v1/sessions" }  # shared
                          route: { cluster: auth, timeout: 2s }
`

const openapi = `openapi: 3.1.1
info:
  title: x
paths:
  /me/roles:
    get: {}
  /sessions/{session_id}:
    delete: {}
  /internal/things:
    post: {}
components:
  schemas:
    /not-a-path:
      type: object
`

func TestReadsRoutesInOrder(t *testing.T) {
	got := GatewayRoutes(envoy)
	want := []Route{
		{false, "/healthz", ""},
		{true, "/v1/me/roles", "auth"},
		{true, "/v1/me", "users"},
		{true, "/v1/sessions", "auth"},
	}
	if !reflect.DeepEqual(got, want) {
		t.Fatalf("got %v, want %v", got, want)
	}
}

func TestReadsOnlyPathKeys(t *testing.T) {
	got := OpenAPIPaths(openapi)
	want := []string{"/me/roles", "/sessions/{session_id}", "/internal/things"}
	if !reflect.DeepEqual(got, want) {
		t.Fatalf("got %v, want %v", got, want)
	}
}

func TestStaffPathsAreOnTheAdminGatewayOnly(t *testing.T) {
	staffOnly := map[string]bool{"/v1/audit-events": true}
	paths := []string{"/audit-events", "/other", "/internal/things"}
	audit := Route{true, "/v1/audit-events", "audit"}
	for name, c := range map[string]struct {
		public, admin []Route
		problems      int
	}{
		"right":            {nil, []Route{audit}, 0},
		"missing":          {nil, nil, 1},
		"public too":       {[]Route{audit}, []Route{audit}, 1},
		"to another":       {nil, []Route{{true, "/v1/audit-events", "auth"}}, 1},
		"internal as well": {nil, []Route{audit, {true, "/v1/internal", "audit"}}, 1},
	} {
		if got := CheckAdminRoutes("audit", "f", paths, c.public, c.admin, staffOnly); len(got) != c.problems {
			t.Errorf("%s: got %v, want %d problems", name, got, c.problems)
		}
	}
}

func TestPicksTheFirstRouteOnWholeSegments(t *testing.T) {
	routes := GatewayRoutes(envoy)
	for path, cluster := range map[string]string{
		"/v1/me/roles": "auth", "/v1/me/loans": "users", "/v1/me": "users", "/v1/sessions/x": "auth",
	} {
		if r, ok := RouteFor(routes, path); !ok || r.Cluster != cluster {
			t.Errorf("%s: got %v, want %s", path, r, cluster)
		}
	}
	if _, ok := RouteFor(routes, "/v1/sessionsx"); ok {
		t.Error("a prefix matches whole segments only")
	}
}

func TestFindsUnroutedWronglyRoutedAndExposedPaths(t *testing.T) {
	routes := GatewayRoutes(envoy)
	if p := CheckRoutes("auth", "auth/v1.yaml", OpenAPIPaths(openapi), routes, nil); len(p) != 0 {
		t.Errorf("auth: %v", p)
	}
	exposed := append(routes, Route{true, "/v1/internal", "users"})
	problems := CheckRoutes("users", "users/v1.yaml", []string{"/me/roles", "/accounts", "/internal/me"}, exposed, nil)
	joined := strings.Join(problems, "\n")
	for _, want := range []string{`sends /v1/me/roles to "auth", not "users"`, "no route for /v1/accounts", "/internal/me is internal"} {
		if !strings.Contains(joined, want) {
			t.Errorf("missing %q in:\n%s", want, joined)
		}
	}
	if p := CheckRoutes("reading", "reading/v1.yaml", []string{"/sessions"}, routes, map[string]bool{"/v1/sessions": true}); len(p) != 0 {
		t.Errorf("a shared name may go to either: %v", p)
	}
}

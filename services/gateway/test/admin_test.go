package gateway_test

import (
	"crypto/rand"
	"crypto/rsa"
	"net/http"
	"os"
	"strings"
	"testing"
)

// The platform's own organisation (services/platform, Roles.PLATFORM).
const platform = "00000000-0000-7000-8000-000000000001"

func bearer(sub, tenant string) map[string]string {
	return map[string]string{"Authorization": "Bearer " + token(key, claims(sub, tenant))}
}

func adminReady() bool {
	for _, base := range []string{admin, "http://admin-elsewhere:8080"} {
		resp, err := getFrom(base, "/readyz", nil)
		if err != nil {
			return false
		}
		resp.Body.Close()
		if resp.StatusCode != http.StatusOK {
			return false
		}
	}
	resp, err := getFrom(admin, "/v1/audit-events", bearer("ready", platform))
	if err != nil {
		return false
	}
	resp.Body.Close()
	return resp.StatusCode == http.StatusOK
}

func status(t *testing.T, base, path string, headers map[string]string) int {
	t.Helper()
	resp, err := getFrom(base, path, headers)
	if err != nil {
		t.Fatal(err)
	}
	resp.Body.Close()
	return resp.StatusCode
}

func refused(t *testing.T, base, path string, headers map[string]string, code int, name string) {
	t.Helper()
	resp, err := getFrom(base, path, headers)
	if err != nil {
		t.Fatal(err)
	}
	assertProblem(t, resp, code, name, strings.SplitN(path, "?", 2)[0])
}

func TestAdminLetsPlatformStaffReachTheirServices(t *testing.T) {
	staff := bearer("staff", platform)
	if got := status(t, admin, "/v1/audit-events?limit=5", staff); got != http.StatusOK {
		t.Errorf("audit: status %d, want 200", got)
	}
	// These services do not run here: 503 shows the gateway tried to reach one.
	for _, path := range []string{"/v1/role-grants", "/v1/applications/queue", "/v1/files/x/links"} {
		refused(t, admin, path, staff, 503, "SERVICE_UNAVAILABLE")
	}
}

func TestAdminRefusesEveryoneElsePastSignIn(t *testing.T) {
	for name, headers := range map[string]map[string]string{
		"signed out":              nil,
		"a reader":                bearer("reader", ""),
		"a library's staff":       bearer("librarian", "01a2d370-1cbf-7464-ba97-6342546c23b1"),
		"a forged header":         {"x-tenant-id": platform},
		"a forged second header":  {"Authorization": bearer("reader", "")["Authorization"], "x-tenant-id": platform},
		"nearly the organisation": bearer("reader", platform+"0"),
	} {
		t.Run(name, func(t *testing.T) {
			for _, path := range []string{"/v1/audit-events", "/v1/role-grants", "/v1/sessionsx", "/v1/sessions/../audit-events"} {
				resp, err := getFrom(admin, path, headers)
				if err != nil {
					t.Fatal(err)
				}
				resp.Body.Close()
				if resp.StatusCode != http.StatusForbidden {
					t.Errorf("%s: status %d, want 403", path, resp.StatusCode)
				}
			}
			refused(t, admin, "/v1/audit-events", headers, 403, "NOT_ALLOWED_HERE")
		})
	}
}

func TestAdminStillRefusesBadTokens(t *testing.T) {
	other, err := rsa.GenerateKey(rand.Reader, 2048)
	if err != nil {
		t.Fatal(err)
	}
	service := claims("library", platform)
	service["aud"] = "audit"
	for name, tok := range map[string]string{
		"wrong key":   token(other, claims("staff", platform)),
		"a service's": token(key, service),
		"not a token": "x",
	} {
		t.Run(name, func(t *testing.T) {
			refused(t, admin, "/v1/audit-events", map[string]string{"Authorization": "Bearer " + tok}, 401, "UNAUTHENTICATED")
		})
	}
}

func TestAdminLetsPeopleSignIn(t *testing.T) {
	for _, path := range []string{"/v1/sessions", "/v1/sessions/two-step", "/v1/tokens", "/v1/mfa/totp", "/v1/me/roles"} {
		if got := status(t, admin, path, nil); got != http.StatusOK {
			t.Errorf("%s: status %d, want 200 from auth", path, got)
		}
	}
}

func TestAdminRoutesOnlyWhatStaffNeed(t *testing.T) {
	staff := bearer("staff", platform)
	for _, path := range []string{"/v1/search", "/v1/accounts", "/v1/me", "/v1/books", "/v1/internal/service-tokens", "/v1/jwks"} {
		refused(t, admin, path, staff, 404, "NOT_FOUND")
	}
}

func TestAdminIsClosedToOtherAddresses(t *testing.T) {
	const elsewhere = "http://admin-elsewhere:8080"
	for name, extra := range map[string]map[string]string{
		"plain":               {},
		"a claimed address":   {"X-Forwarded-For": "203.0.113.7"},
		"claimed another way": {"X-Real-Ip": "203.0.113.7", "X-Envoy-External-Address": "203.0.113.7", "Forwarded": "for=203.0.113.7"},
	} {
		t.Run(name, func(t *testing.T) {
			headers := bearer("staff", platform)
			for k, v := range extra {
				headers[k] = v
			}
			for _, path := range []string{"/v1/audit-events", "/v1/sessions", "/healthz/../v1/audit-events", "/healthz/x"} {
				if got := status(t, elsewhere, path, headers); got != http.StatusForbidden {
					t.Errorf("%s: status %d, want 403", path, got)
				}
			}
			refused(t, elsewhere, "/v1/sessions", headers, 403, "NOT_ALLOWED_HERE")
		})
	}
	if got := status(t, elsewhere, "/healthz", nil); got != http.StatusOK {
		t.Errorf("the cluster's health check: status %d, want 200", got)
	}
}

func TestPublicGatewayHasNoStaffPaths(t *testing.T) {
	refused(t, gateway, "/v1/audit-events", nil, 404, "NOT_FOUND")
}

// A platform token taken from a staff member is of no use away from the admin gateway.
func TestPublicGatewayRefusesPlatformStaff(t *testing.T) {
	staff := bearer("staff", platform)
	for _, path := range []string{"/v1/search", "/v1/applications/queue", "/v1/role-grants", "/v1/me", "/v1/sessionsx", "/v1/search/../role-grants"} {
		if got := status(t, gateway, path, staff); got != http.StatusForbidden {
			t.Errorf("%s: status %d, want 403", path, got)
		}
	}
	refused(t, gateway, "/v1/search", staff, 403, "NOT_ALLOWED_HERE")
	// Switching back and signing out still work.
	for _, path := range []string{"/v1/sessions/current/tenant", "/v1/tokens", "/v1/me/roles"} {
		if got := status(t, gateway, path, staff); got != http.StatusOK {
			t.Errorf("%s: status %d, want 200", path, got)
		}
	}
}

// Envoy cannot include one file in another, so the parts both gateways share are copies.
func TestSharedPartsAreTheSame(t *testing.T) {
	read := func(name string) string {
		b, err := os.ReadFile("/config/" + name)
		if err != nil {
			t.Fatal(err)
		}
		return string(b)
	}
	public, staff := read("envoy.yaml"), read("admin.yaml")
	for _, part := range [][2]string{
		{"use_remote_address:", "tracing:"},
		{"rate_limits:", "- match: { path_separated_prefix:"},
		{"# Errors the gateway makes itself", "http_filters:"},
		{"# Services read a whole body", "# Platform staff work"},
	} {
		cut := func(s, end string) string {
			_, after, ok := strings.Cut(s, part[0])
			if !ok {
				t.Fatalf("%q is missing", part[0])
			}
			got, _, ok := strings.Cut(after, end)
			if !ok {
				t.Fatalf("%q is missing", end)
			}
			return strings.TrimSpace(got)
		}
		end := part[1]
		a := cut(public, end)
		if end == "# Platform staff work" {
			end = "# Past sign-in, only"
		}
		b := cut(staff, end)
		// The admin routes start with a comment of their own.
		b = strings.TrimSpace(strings.TrimSuffix(b, "# Signing in, two-step sign-in, and switching to the platform's organisation."))
		if a != b {
			t.Errorf("the part from %q differs between envoy.yaml and admin.yaml", part[0])
		}
	}
}

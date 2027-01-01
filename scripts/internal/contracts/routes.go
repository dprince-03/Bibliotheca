package contracts

import (
	"fmt"
	"regexp"
	"strings"
)

// Route is one of the gateway's routes, in the order Envoy tries them.
type Route struct {
	Prefix  bool   // path_separated_prefix; otherwise an exact path
	Value   string // such as /v1/sessions
	Cluster string // the service it goes to; empty for a direct response
}

var (
	routeMatch   = regexp.MustCompile(`- match: \{ (path_separated_prefix|path): "([^"]+)" \}`)
	routeCluster = regexp.MustCompile(`cluster: ([a-z0-9-]+)`)
	openAPIPath  = regexp.MustCompile(`^  (/[^:\s]*):\s*$`)
	pathParam    = regexp.MustCompile(`\{[^}]+\}`)
)

// GatewayRoutes reads the routes from services/gateway/envoy.yaml. Each match is followed on its
// own line, or the next, by its route (a cluster) or a direct response.
func GatewayRoutes(envoy string) []Route {
	var routes []Route
	lines := strings.Split(envoy, "\n")
	for i, line := range lines {
		m := routeMatch.FindStringSubmatch(line)
		if m == nil {
			continue
		}
		r := Route{Prefix: m[1] == "path_separated_prefix", Value: m[2]}
		for _, next := range lines[i:min(i+2, len(lines))] {
			if c := routeCluster.FindStringSubmatch(next); c != nil && strings.Contains(next, "route:") {
				r.Cluster = c[1]
				break
			}
		}
		routes = append(routes, r)
	}
	return routes
}

// OpenAPIPaths reads the path keys of one OpenAPI file, such as /sessions/{session_id}.
func OpenAPIPaths(doc string) []string {
	var paths []string
	inPaths := false
	for _, line := range strings.Split(doc, "\n") {
		switch {
		case line == "paths:" || strings.HasPrefix(line, "paths: "):
			inPaths = line == "paths:"
		case len(line) > 0 && line[0] != ' ' && line[0] != '#':
			inPaths = false
		case inPaths:
			if m := openAPIPath.FindStringSubmatch(line); m != nil {
				paths = append(paths, m[1])
			}
		}
	}
	return paths
}

// Route returns the first route Envoy would pick for a request path, if any.
func RouteFor(routes []Route, path string) (Route, bool) {
	for _, r := range routes {
		if r.Prefix && (path == r.Value || strings.HasPrefix(path, r.Value+"/")) {
			return r, true
		}
		if !r.Prefix && path == r.Value {
			return r, true
		}
	}
	return Route{}, false
}

// CheckAdminRoutes lists what is wrong between one service's contract and both gateways, for
// platform staff. The admin gateway routes only some paths, each to its owner and none of them
// internal. staffOnly names paths that the admin gateway must route and the public one must not.
func CheckAdminRoutes(service, file string, paths []string, public, admin []Route, staffOnly map[string]bool) []string {
	var problems []string
	for _, p := range paths {
		request := "/v1" + pathParam.ReplaceAllString(p, "x")
		r, ok := RouteFor(admin, request)
		if ok && strings.HasPrefix(p, "/internal/") {
			problems = append(problems, fmt.Sprintf("%s: %s is internal, but the admin gateway routes it to %q", file, p, r.Cluster))
		} else if ok && r.Cluster != service {
			problems = append(problems, fmt.Sprintf("%s: the admin gateway sends %s to %q, not %q", file, request, r.Cluster, service))
		}
		if !staffOnly[request] {
			continue
		}
		if !ok {
			problems = append(problems, fmt.Sprintf("%s: the admin gateway has no route for %s", file, request))
		}
		if r, ok := RouteFor(public, request); ok {
			problems = append(problems, fmt.Sprintf("%s: %s is for platform staff only, but the public gateway sends it to %q", file, request, r.Cluster))
		}
	}
	return problems
}

// CheckRoutes lists the paths of one service's contract (served under /v1) that the gateway does
// not send to that service. /internal paths are service to service, so the gateway must not route
// them at all. shared names paths that another service may also claim (docs/plan.md, open
// question 27): they must be routed, to either.
func CheckRoutes(service, file string, paths []string, routes []Route, shared map[string]bool) []string {
	var problems []string
	for _, p := range paths {
		request := "/v1" + pathParam.ReplaceAllString(p, "x")
		r, ok := RouteFor(routes, request)
		switch {
		case strings.HasPrefix(p, "/internal/"):
			if ok {
				problems = append(problems, fmt.Sprintf("%s: %s is internal, but the gateway routes it to %q", file, p, r.Cluster))
			}
		case !ok:
			problems = append(problems, fmt.Sprintf("%s: the gateway has no route for %s", file, request))
		case r.Cluster != service && !shared[r.Value]:
			problems = append(problems, fmt.Sprintf("%s: the gateway sends %s to %q, not %q", file, request, r.Cluster, service))
		}
	}
	return problems
}

// Command contractcheck checks the names of events and jobs (docs/EVENTS_AND_JOBS.md):
//
//   - every message with an envelope declares its topic (events.proto) or queue (jobs.proto);
//   - each name is <service>.<thing>.<what happened>.v<N>, starts with its package's service,
//     carries its package's version, and is used once; jobs end in .requested;
//   - the contracts and the docs' catalogue list the same names;
//   - service code quotes no topic or queue that no contract declares;
//   - the gateway routes every public path of each OpenAPI contract to the service that owns it,
//     and no /internal path at all (services/gateway/envoy.yaml), and the admin gateway alone
//     routes the paths for platform staff (admin.yaml).
//
// Run from scripts/: go run ./cmd/contractcheck (or make -C contracts names). Needs buf.
package main

import (
	"bytes"
	"flag"
	"fmt"
	"io/fs"
	"os"
	"os/exec"
	"path/filepath"
	"slices"
	"strings"

	"google.golang.org/protobuf/proto"
	"google.golang.org/protobuf/types/descriptorpb"

	"bibliotheca/scripts/internal/contracts"
)

// Source folders whose quoted names are checked; tests may use made-up topics.
var codeExtensions = map[string]bool{".java": true, ".kt": true, ".py": true, ".rs": true, ".go": true}

func main() {
	root := flag.String("root", "..", "the repository root")
	flag.Parse()

	var out bytes.Buffer
	build := exec.Command("buf", "build", filepath.Join(*root, "contracts"), "-o", "-")
	build.Stdout, build.Stderr = &out, os.Stderr
	if err := build.Run(); err != nil {
		fail("buf build: " + err.Error())
	}
	var set descriptorpb.FileDescriptorSet
	if err := proto.Unmarshal(out.Bytes(), &set); err != nil {
		fail("read the buf image: " + err.Error())
	}

	names, problems := contracts.FromDescriptors(&set)
	catalogue, err := os.ReadFile(filepath.Join(*root, "docs", "EVENTS_AND_JOBS.md"))
	if err != nil {
		fail(err.Error())
	}
	problems = append(problems, contracts.Compare(names, contracts.FromCatalogue(string(catalogue)))...)

	for _, dir := range []string{"services", "scripts/cmd"} {
		err := filepath.WalkDir(filepath.Join(*root, dir), func(path string, d fs.DirEntry, err error) error {
			if err != nil {
				return err
			}
			if d.IsDir() {
				switch d.Name() {
				case "build", "target", "node_modules", ".gradle", ".venv", "test", "tests":
					return filepath.SkipDir
				}
				return nil
			}
			if !codeExtensions[filepath.Ext(path)] || strings.HasSuffix(path, "_test.go") {
				return nil
			}
			src, err := os.ReadFile(path)
			if err != nil {
				return err
			}
			rel, _ := filepath.Rel(*root, path)
			problems = append(problems, contracts.InCode(rel, string(src), names)...)
			return nil
		})
		if err != nil {
			fail(err.Error())
		}
	}

	routeProblems, paths := checkRoutes(*root)
	problems = append(problems, routeProblems...)

	if len(problems) > 0 {
		for _, p := range problems {
			fmt.Fprintln(os.Stderr, p)
		}
		fail(fmt.Sprintf("%d problems", len(problems)))
	}
	fmt.Printf("ok: %d topics and queues, named as docs/EVENTS_AND_JOBS.md says\n", len(names))
	fmt.Printf("ok: %d API paths, each routed by a gateway to its owner\n", paths)
}

// Resource names that two services claim until docs/plan.md open question 27 is settled. The
// gateway sends each to one of them; the other's paths are not checked.
var sharedPaths = map[string]bool{
	"/v1/sessions": true, // auth and reading
	"/v1/exports":  true, // users and notes
	"/v1/imports":  true, // books and classroom
}

// Paths for platform staff only: the admin gateway routes them and the public gateway does not.
var staffOnly = map[string]bool{"/v1/audit-events": true}

func checkRoutes(root string) ([]string, int) {
	envoy, err := os.ReadFile(filepath.Join(root, "services", "gateway", "envoy.yaml"))
	if err != nil {
		fail(err.Error())
	}
	routes := contracts.GatewayRoutes(string(envoy))
	adminFile, err := os.ReadFile(filepath.Join(root, "services", "gateway", "admin.yaml"))
	if err != nil {
		fail(err.Error())
	}
	admin := contracts.GatewayRoutes(string(adminFile))
	files, err := filepath.Glob(filepath.Join(root, "contracts", "openapi", "*", "v1.yaml"))
	if err != nil {
		fail(err.Error())
	}
	var problems []string
	count := 0
	for _, f := range files {
		service := filepath.Base(filepath.Dir(f))
		if service == "common" {
			continue
		}
		doc, err := os.ReadFile(f)
		if err != nil {
			fail(err.Error())
		}
		paths := contracts.OpenAPIPaths(string(doc))
		count += len(paths)
		rel, _ := filepath.Rel(root, f)
		problems = append(problems, contracts.CheckAdminRoutes(service, rel, paths, routes, admin, staffOnly)...)
		public := slices.DeleteFunc(slices.Clone(paths), func(p string) bool { return staffOnly["/v1"+p] })
		problems = append(problems, contracts.CheckRoutes(service, rel, public, routes, sharedPaths)...)
	}
	return problems, count
}

func fail(msg string) {
	fmt.Fprintln(os.Stderr, "contractcheck:", msg)
	os.Exit(1)
}

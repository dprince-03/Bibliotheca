// Command contractcheck checks the names of events and jobs (docs/EVENTS_AND_JOBS.md):
//
//   - every message with an envelope declares its topic (events.proto) or queue (jobs.proto);
//   - each name is <service>.<thing>.<what happened>.v<N>, starts with its package's service,
//     carries its package's version, and is used once; jobs end in .requested;
//   - the contracts and the docs' catalogue list the same names;
//   - service code quotes no topic or queue that no contract declares.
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

	if len(problems) > 0 {
		for _, p := range problems {
			fmt.Fprintln(os.Stderr, p)
		}
		fail(fmt.Sprintf("%d naming problems", len(problems)))
	}
	fmt.Printf("ok: %d topics and queues, named as docs/EVENTS_AND_JOBS.md says\n", len(names))
}

func fail(msg string) {
	fmt.Fprintln(os.Stderr, "contractcheck:", msg)
	os.Exit(1)
}

// Package contracts checks the names of events and jobs (docs/EVENTS_AND_JOBS.md, "Naming"):
// in the Protobuf contracts, in the docs' catalogue, and in service code.
package contracts

import (
	"fmt"
	"regexp"
	"sort"
	"strings"

	"google.golang.org/protobuf/types/descriptorpb"
)

// Kind is where a message travels.
type Kind string

const (
	Event Kind = "event" // Kafka, events.proto, "// Topic: <name>."
	Job   Kind = "job"   // RabbitMQ, jobs.proto, "// Queue: <name>."
)

// Name is one topic or queue, as a contract declares it.
type Name struct {
	Name    string
	Kind    Kind
	Message string // the full message name, such as bibliotheca.borrow.v1.LoanStarted
	File    string
}

const envelopeType = ".bibliotheca.common.v1.Envelope"

var (
	// <service>.<word>[.<word>...].v<N>; words are lower case, hyphens allowed.
	namePattern    = regexp.MustCompile(`^[a-z]+(\.[a-z][a-z-]*)+\.v[1-9][0-9]*$`)
	packagePattern = regexp.MustCompile(`^bibliotheca\.([a-z]+)\.(v[1-9][0-9]*)$`)
	declaration    = regexp.MustCompile(`^\s*(Topic|Queue):\s*(\S+?)\.?(\s|$)`)
)

// FromDescriptors reads every topic and queue name from a buf image, and lists every rule a
// contract breaks.
func FromDescriptors(set *descriptorpb.FileDescriptorSet) ([]Name, []string) {
	var names []Name
	var problems []string
	for _, file := range set.GetFile() {
		path := file.GetName()
		if !strings.HasPrefix(path, "bibliotheca/") {
			continue
		}
		base := path[strings.LastIndex(path, "/")+1:]
		pkg := packagePattern.FindStringSubmatch(file.GetPackage())
		comments := leadingComments(file)
		for i, msg := range file.GetMessageType() {
			full := file.GetPackage() + "." + msg.GetName()
			where := fmt.Sprintf("%s: %s", path, msg.GetName())
			hasEnvelope := false
			for _, f := range msg.GetField() {
				if f.GetTypeName() != envelopeType {
					continue
				}
				hasEnvelope = true
				if f.GetNumber() != 1 || f.GetName() != "envelope" {
					problems = append(problems, where+": the envelope must be field 1, named envelope (the platform library reads it there)")
				}
			}
			decl := declaration.FindStringSubmatch(comments[i])
			switch {
			case hasEnvelope && decl == nil:
				problems = append(problems, where+": a message with an envelope needs a \"// Topic: <name>.\" or \"// Queue: <name>.\" comment")
				continue
			case !hasEnvelope && decl != nil:
				problems = append(problems, where+": declares "+decl[2]+" but has no envelope")
				continue
			case decl == nil:
				continue // a part of another message, such as audit's Actor
			}
			n := Name{Name: decl[2], Message: full, File: path}
			switch {
			case decl[1] == "Topic" && base == "events.proto":
				n.Kind = Event
			case decl[1] == "Queue" && base == "jobs.proto":
				n.Kind = Job
			default:
				problems = append(problems, where+": a "+decl[1]+" belongs in "+map[string]string{"Topic": "events.proto", "Queue": "jobs.proto"}[decl[1]])
				continue
			}
			problems = append(problems, nameProblems(n, pkg)...)
			names = append(names, n)
		}
	}
	return names, append(problems, duplicates(names)...)
}

func nameProblems(n Name, pkg []string) []string {
	where := fmt.Sprintf("%s: %s", n.File, n.Name)
	if !namePattern.MatchString(n.Name) {
		return []string{where + ": not <service>.<thing>.<what happened>.v<N> in lower case"}
	}
	var problems []string
	parts := strings.Split(n.Name, ".")
	if pkg == nil {
		problems = append(problems, where+": the package must be bibliotheca.<service>.v<N>")
	} else {
		if parts[0] != pkg[1] {
			problems = append(problems, where+": must start with the package's service, "+pkg[1])
		}
		if parts[len(parts)-1] != pkg[2] {
			problems = append(problems, where+": its version must be the package's, "+pkg[2])
		}
	}
	requested := parts[len(parts)-2] == "requested"
	if n.Kind == Job && !requested {
		problems = append(problems, where+": a job's name ends in .requested.v<N>")
	}
	if n.Kind == Event && requested {
		problems = append(problems, where+": an event says what happened; .requested is for jobs")
	}
	return problems
}

func duplicates(names []Name) []string {
	seen := map[string]string{}
	var problems []string
	for _, n := range names {
		if first, ok := seen[n.Name]; ok {
			problems = append(problems, fmt.Sprintf("%s: %s is also declared by %s", n.Message, n.Name, first))
			continue
		}
		seen[n.Name] = n.Message
	}
	return problems
}

// leadingComments maps each top-level message index to the comment just above it.
func leadingComments(file *descriptorpb.FileDescriptorProto) map[int]string {
	out := map[int]string{}
	for _, loc := range file.GetSourceCodeInfo().GetLocation() {
		p := loc.GetPath()
		if len(p) == 2 && p[0] == 4 { // FileDescriptorProto.message_type = 4
			out[int(p[1])] = strings.TrimSpace(loc.GetLeadingComments())
		}
	}
	return out
}

var (
	tableCell = regexp.MustCompile("^\\|\\s*([^|]+)\\|")
	backticks = regexp.MustCompile("`([^`]+)`")
)

// FromCatalogue reads the names in the first column of every table in docs/EVENTS_AND_JOBS.md.
// A row may shorten its later names: `users.role.granted.v1` / `revoked.v1` is two names.
func FromCatalogue(markdown string) []string {
	var names []string
	for _, line := range strings.Split(markdown, "\n") {
		cell := tableCell.FindStringSubmatch(line)
		if cell == nil {
			continue
		}
		var first []string
		for _, m := range backticks.FindAllStringSubmatch(cell[1], -1) {
			token := m[1]
			switch {
			case namePattern.MatchString(token) && strings.Count(token, ".") >= 2 && first == nil:
				first = strings.Split(token, ".")
				names = append(names, token)
			case first != nil && regexp.MustCompile(`^[a-z][a-z-]*\.v[0-9]+$`).MatchString(token):
				names = append(names, strings.Join(first[:len(first)-2], ".")+"."+token)
			}
		}
	}
	return names
}

// Compare lists names that are in only one of the contracts and the catalogue.
func Compare(contracts []Name, catalogue []string) []string {
	inContracts := map[string]bool{}
	for _, n := range contracts {
		inContracts[n.Name] = true
	}
	inCatalogue := map[string]bool{}
	var problems []string
	for _, c := range catalogue {
		inCatalogue[c] = true
		if !inContracts[c] {
			problems = append(problems, "docs/EVENTS_AND_JOBS.md lists "+c+", which no contract declares")
		}
	}
	for _, n := range contracts {
		if !inCatalogue[n.Name] {
			problems = append(problems, n.File+" declares "+n.Name+", which docs/EVENTS_AND_JOBS.md does not list")
		}
	}
	sort.Strings(problems)
	return problems
}

var literal = regexp.MustCompile(`"([a-z]+(?:\.[a-z][a-z-]*)+\.v[1-9][0-9]*)"`)

// InCode lists quoted names in a source file that look like a topic or queue of a known
// service but that no contract declares, such as a misspelt topic in a listener.
func InCode(path, source string, contracts []Name) []string {
	declared := map[string]bool{}
	services := map[string]bool{}
	for _, n := range contracts {
		declared[n.Name] = true
		services[strings.SplitN(n.Name, ".", 2)[0]] = true
	}
	var problems []string
	for i, line := range strings.Split(source, "\n") {
		for _, m := range literal.FindAllStringSubmatch(line, -1) {
			name := m[1]
			if services[strings.SplitN(name, ".", 2)[0]] && !declared[name] {
				problems = append(problems, fmt.Sprintf("%s:%d: %s is not declared by any contract", path, i+1, name))
			}
		}
	}
	return problems
}

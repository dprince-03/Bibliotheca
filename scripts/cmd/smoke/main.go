// Command smoke checks slice 0 on the local cluster (docs/BUILD_PLAN.md, "Done when"):
//
//  1. Only the admin gateway leads to audit, and not without a token.
//  2. A sensitive action lands in audit: an audit.action.recorded.v1 event sent to Kafka can be
//     read back through the admin gateway with a staff token, with its trace ID kept.
//  3. One trace covers both hops: Tempo holds a trace with spans from the admin gateway and audit,
//     and none of its spans carries a caller's address, user agent or query string (rule 7).
//
// Run it with `make -C deploy local-smoke` once `make -C deploy local-up` is done.
package main

import (
	"context"
	"crypto/rand"
	"encoding/hex"
	"encoding/json"
	"errors"
	"flag"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"os"
	"strconv"
	"strings"
	"time"

	"github.com/twmb/franz-go/pkg/kgo"
	"google.golang.org/protobuf/encoding/protowire"

	"bibliotheca/scripts/internal/devauth"
	"bibliotheca/scripts/internal/ids"
)

const topic = "audit.action.recorded.v1"

// The platform's own organisation, which platform staff belong to.
const platform = "00000000-0000-7000-8000-000000000001"

func main() {
	gateway := flag.String("gateway", "http://127.0.0.1:8080", "the gateway")
	admin := flag.String("admin", "http://127.0.0.1:8081", "the admin gateway")
	kafka := flag.String("kafka", "127.0.0.1:9094", "Kafka's host listener")
	grafana := flag.String("grafana", "http://127.0.0.1:3300", "Grafana, for the Tempo API")
	keyPath := flag.String("key", "../deploy/local/.dev/signing-key.pem", "the local signing key")
	wait := flag.Duration("wait", 90*time.Second, "how long to wait for each step")
	flag.Parse()

	ctx := context.Background()
	// Traces from earlier runs do not count: Tempo is searched from here on.
	started := time.Now().Add(-time.Second).Unix()
	key, err := devauth.LoadOrCreateKey(*keyPath)
	check("load the signing key", err)
	http := &http.Client{Timeout: 10 * time.Second}

	// 1. audit is for platform staff only: the public gateway has no path to it, and the admin
	// gateway asks for platform staff's token.
	for _, c := range []struct {
		base string
		want int
	}{{*gateway, 404}, {*admin, 403}} {
		status, _, err := get(http, c.base+"/v1/audit-events", "")
		check("call "+c.base, err)
		if status != c.want {
			fail(fmt.Sprintf("1. %s without a token should answer %d, got %d", c.base, c.want, status))
		}
	}
	fmt.Println("ok 1. only the admin gateway leads to audit, and not without a token")

	// 2. A sensitive action lands in audit.
	actor := ids.New().String()
	traceID := randomHex(16)
	message := actionRecorded(ids.New().String(), actor, traceID)
	client, err := kgo.NewClient(kgo.SeedBrokers(*kafka), kgo.AllowAutoTopicCreation())
	check("connect to Kafka", err)
	defer client.Close()
	check("send the event", client.ProduceSync(ctx, &kgo.Record{
		Topic: topic, Key: []byte(actor), Value: message,
	}).FirstErr())

	token, err := devauth.Token(key, devauth.Claims{
		Subject: ids.New().String(), TenantID: platform, Roles: []string{"audit.read"},
	}, time.Now())
	check("sign a token", err)
	var page struct {
		Items []struct {
			ID      string `json:"id"`
			TraceID string `json:"trace_id"`
		} `json:"items"`
	}
	err = poll(*wait, func() error {
		status, body, err := get(http, *admin+"/v1/audit-events?actor_account_id="+actor, token)
		if err != nil {
			return err
		}
		if status != 200 {
			return fmt.Errorf("status %d: %s", status, body)
		}
		if err := json.Unmarshal(body, &page); err != nil {
			return err
		}
		if len(page.Items) != 1 {
			return fmt.Errorf("%d records so far", len(page.Items))
		}
		return nil
	})
	check("2. read the record back through the admin gateway", err)
	if page.Items[0].TraceID != traceID {
		fail(fmt.Sprintf("2. the record's trace ID is %q, the event's was %q", page.Items[0].TraceID, traceID))
	}
	fmt.Println("ok 2. a sensitive action lands in audit")

	// 3. One trace across the admin gateway and audit.
	query := `{ resource.service.name = "gateway-admin" } && { resource.service.name = "audit" }`
	var found string
	err = poll(*wait, func() error {
		end := time.Now().Unix()
		u := *grafana + "/api/datasources/proxy/uid/tempo/api/search?" + url.Values{
			"q": {query}, "start": {strconv.FormatInt(started, 10)}, "end": {strconv.FormatInt(end+1, 10)},
		}.Encode()
		status, body, err := get(http, u, "")
		if err != nil {
			return err
		}
		if status != 200 {
			return fmt.Errorf("Tempo search: status %d: %s", status, body)
		}
		var result struct {
			Traces []struct {
				TraceID string `json:"traceID"`
				Start   string `json:"startTimeUnixNano"`
			} `json:"traces"`
		}
		if err := json.Unmarshal(body, &result); err != nil {
			return err
		}
		// Tempo's time range is coarse and its order is not newest first: keep only traces
		// that began during this run, and take the newest.
		var newest int64
		for _, t := range result.Traces {
			start, err := strconv.ParseInt(t.Start, 10, 64)
			if err == nil && start >= started*1e9 && start > newest {
				newest, found = start, t.TraceID
			}
		}
		if found == "" {
			return errors.New("no trace from this run with both services yet")
		}
		return nil
	})
	check("3. find a trace across the admin gateway and audit", err)
	status, body, err := get(http, *grafana+"/api/datasources/proxy/uid/tempo/api/v2/traces/"+found, "")
	check("3. read the trace", err)
	if status != 200 {
		fail(fmt.Sprintf("3. read the trace: status %d", status))
	}
	if leaks := personalAttributes(body); len(leaks) > 0 {
		fail(fmt.Sprintf("3. the trace carries personal data: %v", leaks))
	}
	fmt.Printf("ok 3. one trace covers the admin gateway and audit: %s/explore (trace %s)\n", *grafana, found)
}

// forbidden are span attributes the collector must remove (deploy/otel/collector.yaml).
var forbidden = map[string]bool{
	"client.address": true, "peer.address": true, "user_agent": true,
	"user_agent.original": true, "url.query": true,
}

// personalAttributes lists what in a Tempo trace (OTLP JSON) should have been removed.
func personalAttributes(trace []byte) []string {
	var t struct {
		Trace struct {
			ResourceSpans []struct {
				ScopeSpans []struct {
					Spans []struct {
						Name       string `json:"name"`
						Attributes []struct {
							Key   string `json:"key"`
							Value struct {
								String string `json:"stringValue"`
							} `json:"value"`
						} `json:"attributes"`
					} `json:"spans"`
				} `json:"scopeSpans"`
			} `json:"resourceSpans"`
		} `json:"trace"`
	}
	if err := json.Unmarshal(trace, &t); err != nil {
		return []string{"unreadable trace: " + err.Error()}
	}
	var leaks []string
	for _, rs := range t.Trace.ResourceSpans {
		for _, ss := range rs.ScopeSpans {
			for _, span := range ss.Spans {
				for _, a := range span.Attributes {
					query := (a.Key == "http.url" || a.Key == "url.full") && strings.Contains(a.Value.String, "?")
					if forbidden[a.Key] || query {
						leaks = append(leaks, span.Name+": "+a.Key)
					}
				}
			}
		}
	}
	return leaks
}

// actionRecorded encodes a bibliotheca.audit.v1.ActionRecorded
// (contracts/proto/bibliotheca/audit/v1/events.proto), field by field.
func actionRecorded(eventID, actor, traceID string) []byte {
	var envelope []byte
	envelope = protowire.AppendTag(envelope, 1, protowire.BytesType)
	envelope = protowire.AppendString(envelope, eventID)
	envelope = protowire.AppendTag(envelope, 2, protowire.BytesType)
	envelope = protowire.AppendString(envelope, time.Now().UTC().Format(time.RFC3339Nano))
	envelope = protowire.AppendTag(envelope, 3, protowire.BytesType)
	envelope = protowire.AppendString(envelope, "smoke")
	envelope = protowire.AppendTag(envelope, 5, protowire.BytesType)
	envelope = protowire.AppendString(envelope, "00-"+traceID+"-"+randomHex(8)+"-01")

	var actorMsg []byte
	actorMsg = protowire.AppendTag(actorMsg, 1, protowire.VarintType)
	actorMsg = protowire.AppendVarint(actorMsg, 1) // ACTOR_TYPE_ACCOUNT
	actorMsg = protowire.AppendTag(actorMsg, 2, protowire.BytesType)
	actorMsg = protowire.AppendString(actorMsg, actor)

	var event []byte
	event = protowire.AppendTag(event, 1, protowire.BytesType)
	event = protowire.AppendBytes(event, envelope)
	event = protowire.AppendTag(event, 2, protowire.BytesType)
	event = protowire.AppendString(event, "scripts.smoke.ran")
	event = protowire.AppendTag(event, 3, protowire.BytesType)
	event = protowire.AppendBytes(event, actorMsg)
	return event
}

func get(c *http.Client, u, token string) (int, []byte, error) {
	req, err := http.NewRequest(http.MethodGet, u, nil)
	if err != nil {
		return 0, nil, err
	}
	if token != "" {
		req.Header.Set("Authorization", "Bearer "+token)
	}
	resp, err := c.Do(req)
	if err != nil {
		return 0, nil, err
	}
	defer resp.Body.Close()
	body, err := io.ReadAll(io.LimitReader(resp.Body, 1<<20))
	return resp.StatusCode, body, err
}

func poll(limit time.Duration, try func() error) error {
	deadline := time.Now().Add(limit)
	for {
		err := try()
		if err == nil || time.Now().After(deadline) {
			return err
		}
		time.Sleep(2 * time.Second)
	}
}

func randomHex(n int) string {
	b := make([]byte, n)
	_, _ = rand.Read(b)
	return hex.EncodeToString(b)
}

func check(step string, err error) {
	if err != nil {
		fail(step + ": " + err.Error())
	}
}

func fail(msg string) {
	fmt.Fprintln(os.Stderr, "FAIL", msg)
	os.Exit(1)
}

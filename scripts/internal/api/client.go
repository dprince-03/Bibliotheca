// Package api is a small client for the Bibliotheca REST API, used by the dev tools.
// Tools write data only through the public APIs, never into a service's database.
package api

import (
	"context"
	"fmt"
	"io"
	"net/http"
	"net/url"
	"strings"
	"time"
)

// Client calls one Bibliotheca API base URL, such as http://127.0.0.1:8080/v1.
type Client struct {
	base *url.URL
	http *http.Client
}

// New checks the base URL and returns a client with a 10-second timeout.
func New(base string) (*Client, error) {
	u, err := url.Parse(strings.TrimRight(base, "/"))
	if err != nil {
		return nil, fmt.Errorf("parse API URL: %w", err)
	}
	if u.Scheme != "http" && u.Scheme != "https" {
		return nil, fmt.Errorf("API URL must be http or https, got %q", base)
	}
	if !strings.HasSuffix(u.Path, "/v1") {
		return nil, fmt.Errorf("API URL must end in the version, /v1: %q", base)
	}
	return &Client{base: u, http: &http.Client{Timeout: 10 * time.Second}}, nil
}

// URL joins a resource path such as "libraries" onto the base URL.
func (c *Client) URL(resource string) string {
	return c.base.JoinPath(strings.Trim(resource, "/")).String()
}

// Healthy reports whether the gateway answers /healthz.
func (c *Client) Healthy(ctx context.Context) error {
	root := *c.base
	root.Path = strings.TrimSuffix(root.Path, "/v1") + "/healthz"
	req, err := http.NewRequestWithContext(ctx, http.MethodGet, root.String(), nil)
	if err != nil {
		return err
	}
	resp, err := c.http.Do(req)
	if err != nil {
		return fmt.Errorf("gateway not reachable: %w", err)
	}
	defer resp.Body.Close()
	_, _ = io.Copy(io.Discard, resp.Body)
	if resp.StatusCode != http.StatusOK {
		return fmt.Errorf("gateway health check: status %d", resp.StatusCode)
	}
	return nil
}

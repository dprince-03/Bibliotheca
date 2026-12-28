// Package devauth signs tokens with a key made on this machine, for the local cluster before
// the auth service exists (deploy/local). Never use it outside local development.
package devauth

import (
	"crypto"
	"crypto/rand"
	"crypto/rsa"
	"crypto/sha256"
	"crypto/x509"
	"encoding/base64"
	"encoding/json"
	"encoding/pem"
	"errors"
	"fmt"
	"math/big"
	"os"
	"path/filepath"
	"time"
)

// Audience is the token audience the local services expect (TOKEN_AUDIENCE).
const Audience = "bibliotheca"

// KeyID names the key in the key set and in each token's header.
const KeyID = "local-dev"

// LoadOrCreateKey reads the PEM key at path, or makes a new 2048-bit RSA key there, readable
// only by this user.
func LoadOrCreateKey(path string) (*rsa.PrivateKey, error) {
	data, err := os.ReadFile(path)
	if errors.Is(err, os.ErrNotExist) {
		key, err := rsa.GenerateKey(rand.Reader, 2048)
		if err != nil {
			return nil, fmt.Errorf("make key: %w", err)
		}
		if err := os.MkdirAll(filepath.Dir(path), 0o700); err != nil {
			return nil, err
		}
		block := &pem.Block{Type: "PRIVATE KEY", Bytes: mustPKCS8(key)}
		if err := os.WriteFile(path, pem.EncodeToMemory(block), 0o600); err != nil {
			return nil, fmt.Errorf("save key: %w", err)
		}
		return key, nil
	}
	if err != nil {
		return nil, fmt.Errorf("read key: %w", err)
	}
	block, _ := pem.Decode(data)
	if block == nil {
		return nil, fmt.Errorf("%s holds no PEM key", path)
	}
	parsed, err := x509.ParsePKCS8PrivateKey(block.Bytes)
	if err != nil {
		return nil, fmt.Errorf("parse key: %w", err)
	}
	key, ok := parsed.(*rsa.PrivateKey)
	if !ok {
		return nil, fmt.Errorf("%s is not an RSA key", path)
	}
	return key, nil
}

func mustPKCS8(key *rsa.PrivateKey) []byte {
	b, err := x509.MarshalPKCS8PrivateKey(key)
	if err != nil {
		panic(err) // cannot fail for an RSA key
	}
	return b
}

// JWKS is the public key set, as auth will serve it at /v1/jwks.
func JWKS(key *rsa.PrivateKey) ([]byte, error) {
	pub := key.PublicKey
	return json.Marshal(map[string]any{"keys": []map[string]string{{
		"kty": "RSA",
		"use": "sig",
		"alg": "RS256",
		"kid": KeyID,
		"n":   b64(pub.N.Bytes()),
		"e":   b64(big.NewInt(int64(pub.E)).Bytes()),
	}}})
}

// Claims for a token. Subject is required; TenantID and Roles are optional.
type Claims struct {
	Subject  string
	TenantID string
	Roles    []string
	TTL      time.Duration // 10 minutes when zero, like auth's access tokens
}

// Token signs an RS256 JWT.
func Token(key *rsa.PrivateKey, c Claims, now time.Time) (string, error) {
	if c.Subject == "" {
		return "", errors.New("a token needs a subject")
	}
	ttl := c.TTL
	if ttl == 0 {
		ttl = 10 * time.Minute
	}
	payload := map[string]any{
		"sub": c.Subject,
		"aud": Audience,
		"iat": now.Unix(),
		"exp": now.Add(ttl).Unix(),
	}
	if c.TenantID != "" {
		payload["tenant_id"] = c.TenantID
	}
	if len(c.Roles) > 0 {
		payload["roles"] = c.Roles
	}
	header, _ := json.Marshal(map[string]string{"alg": "RS256", "typ": "JWT", "kid": KeyID})
	body, err := json.Marshal(payload)
	if err != nil {
		return "", err
	}
	signingInput := b64(header) + "." + b64(body)
	digest := sha256.Sum256([]byte(signingInput))
	sig, err := rsa.SignPKCS1v15(rand.Reader, key, crypto.SHA256, digest[:])
	if err != nil {
		return "", fmt.Errorf("sign: %w", err)
	}
	return signingInput + "." + b64(sig), nil
}

func b64(b []byte) string { return base64.RawURLEncoding.EncodeToString(b) }

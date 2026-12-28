package devauth

import (
	"crypto"
	"crypto/rsa"
	"crypto/sha256"
	"encoding/base64"
	"encoding/json"
	"path/filepath"
	"strings"
	"testing"
	"time"
)

func TestTheKeyIsKeptAndReused(t *testing.T) {
	path := filepath.Join(t.TempDir(), "dev", "key.pem")
	first, err := LoadOrCreateKey(path)
	if err != nil {
		t.Fatal(err)
	}
	second, err := LoadOrCreateKey(path)
	if err != nil {
		t.Fatal(err)
	}
	if !first.Equal(second) {
		t.Fatal("a second load made a new key")
	}
}

func TestATokenVerifiesWithTheKeySet(t *testing.T) {
	key, err := LoadOrCreateKey(filepath.Join(t.TempDir(), "key.pem"))
	if err != nil {
		t.Fatal(err)
	}
	now := time.Unix(1_800_000_000, 0)
	token, err := Token(key, Claims{Subject: "s", Roles: []string{"audit.read"}}, now)
	if err != nil {
		t.Fatal(err)
	}
	parts := strings.Split(token, ".")
	if len(parts) != 3 {
		t.Fatalf("not a JWT: %q", token)
	}
	sig, _ := base64.RawURLEncoding.DecodeString(parts[2])
	digest := sha256.Sum256([]byte(parts[0] + "." + parts[1]))
	if err := rsa.VerifyPKCS1v15(&key.PublicKey, crypto.SHA256, digest[:], sig); err != nil {
		t.Fatalf("signature: %v", err)
	}
	body, _ := base64.RawURLEncoding.DecodeString(parts[1])
	var claims map[string]any
	if err := json.Unmarshal(body, &claims); err != nil {
		t.Fatal(err)
	}
	if claims["aud"] != Audience || claims["exp"] != float64(now.Add(10*time.Minute).Unix()) {
		t.Fatalf("claims: %v", claims)
	}
	if _, ok := claims["tenant_id"]; ok {
		t.Fatal("a token with no tenant must not carry tenant_id")
	}
	set, err := JWKS(key)
	if err != nil || !strings.Contains(string(set), `"kid":"local-dev"`) {
		t.Fatalf("key set: %s %v", set, err)
	}
}

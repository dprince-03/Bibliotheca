package ids

import (
	"regexp"
	"testing"
)

func TestNewIsAVersion7UUID(t *testing.T) {
	re := regexp.MustCompile(`^[0-9a-f]{8}-[0-9a-f]{4}-7[0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$`)
	a, b := New().String(), New().String()
	if !re.MatchString(a) || a == b {
		t.Fatalf("got %s and %s", a, b)
	}
}

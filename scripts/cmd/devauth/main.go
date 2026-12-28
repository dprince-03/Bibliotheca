// Command devauth stands in for auth on a local cluster (deploy/local/README.md).
//
//	devauth jwks  -key PATH                  print the public key set; makes the key if missing
//	devauth token -key PATH [-roles a,b] [-tenant ID] [-sub ID]
//	                                         print a signed 10-minute token
package main

import (
	"flag"
	"fmt"
	"os"
	"strings"
	"time"

	"bibliotheca/scripts/internal/devauth"
	"bibliotheca/scripts/internal/ids"
)

func main() {
	if len(os.Args) < 2 {
		fail("usage: devauth jwks|token -key PATH ...")
	}
	flags := flag.NewFlagSet(os.Args[1], flag.ExitOnError)
	keyPath := flags.String("key", "../deploy/local/.dev/signing-key.pem", "the local signing key")
	roles := flags.String("roles", "", "comma-separated roles, such as audit.read")
	tenant := flags.String("tenant", "", "tenant ID; empty for a reader")
	sub := flags.String("sub", "", "account ID; a new one when empty")
	_ = flags.Parse(os.Args[2:])

	key, err := devauth.LoadOrCreateKey(*keyPath)
	if err != nil {
		fail(err.Error())
	}
	switch os.Args[1] {
	case "jwks":
		set, err := devauth.JWKS(key)
		if err != nil {
			fail(err.Error())
		}
		fmt.Println(string(set))
	case "token":
		subject := *sub
		if subject == "" {
			subject = ids.New().String()
		}
		claims := devauth.Claims{Subject: subject, TenantID: *tenant}
		if *roles != "" {
			claims.Roles = strings.Split(*roles, ",")
		}
		token, err := devauth.Token(key, claims, time.Now())
		if err != nil {
			fail(err.Error())
		}
		fmt.Println(token)
	default:
		fail("unknown command " + os.Args[1])
	}
}

func fail(msg string) {
	fmt.Fprintln(os.Stderr, "devauth:", msg)
	os.Exit(1)
}

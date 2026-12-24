# Security policy

## Reporting a vulnerability

Email **security@[domain to be chosen]** with:

- What you found and where
- Steps to reproduce
- The impact you think it has

Do not open a public issue, and do not access, change or delete other people's data while testing.

We will:

| Step | Target |
| --- | --- |
| Acknowledge your report | 2 working days |
| Give a first assessment | 5 working days |
| Fix critical issues | 7 days |
| Fix high issues | 30 days |
| Tell you when it is fixed | On release |

A `/.well-known/security.txt` file will point here on every public domain.

## Scope

In scope: the marketing website, the Bibliotheca web, desktop and mobile apps, the public API, and every service behind them.

Out of scope: denial-of-service testing, social engineering, physical attacks, and third-party services we use (report those to the vendor).

## Supported versions

Only the latest release of each app and the current versions of each API are supported. Deprecated API versions get security fixes until their sunset date.

## How we build securely

See [docs/SECURITY_AND_PRIVACY.md](docs/SECURITY_AND_PRIVACY.md) for authentication, authorisation, encryption, children's data, copy protection and the threat model.

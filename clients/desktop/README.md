# desktop

The Bibliotheca desktop app: a Tauri 2 shell around the web app's static build, so desktop reuses the web designs (ADR 0013). Windows 10+, macOS 13+, Ubuntu 22.04+.

A runnable shell: it opens `clients/web` in a native window and has one passing test. No native extras yet.

## Run it

Needs Rust and the [Tauri prerequisites](https://v2.tauri.app/start/prerequisites/) for your system.

- `make dev`: run with the web app's dev server
- `make test`, `make lint` (rustfmt, clippy)
- `make build`: build `clients/web` to `out/`, then the installers

## Before the first release

- Replace the placeholder icon: `npx tauri icon <logo.png>` once the logo exists (open question 7).
- Signed installers and the Tauri updater (docs/DEPLOYMENT.md).
- Tighten the content security policy's `connect-src` to the API domain once it is chosen.
- Copy protection on desktop follows the web reader unless a Readium LCP desktop module is licensed.

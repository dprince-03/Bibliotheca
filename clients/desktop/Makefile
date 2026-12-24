.PHONY: dev test lint build web

# Tauri reads the web app's static build at compile time, so build it first if missing.
web:
	@test -d ../web/out || (cd ../web && npm ci && npm run build)

dev: ## Runs the web app's dev server and opens it in the desktop shell
	npm install && npm run dev

test: web
	cd src-tauri && cargo test --locked

lint: web
	cd src-tauri && cargo fmt --check && cargo clippy --locked --all-targets -- -D warnings

build: ## Builds the web app's static export, then signed installers
	npm install && npm run build

.PHONY: dev test lint build image

dev:
	set -a; [ -f .env ] && . ./.env; set +a; cargo run

test:
	cargo test --locked

lint:
	cargo fmt --check && cargo clippy --locked --all-targets -- -D warnings

build:
	cargo build --release --locked

image:
	docker build -t bibliotheca/$(notdir $(CURDIR)):dev .

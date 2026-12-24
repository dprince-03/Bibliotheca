.PHONY: dev test lint build image

dev:
	docker compose -f compose.dev.yml up -d --wait
	set -a; [ -f .env ] && . ./.env; set +a; uv run uvicorn app.main:app --reload --port $${PORT:-8080}

test:
	uv run pytest

lint:
	uv run ruff format --check . && uv run ruff check . && uv run mypy app

build:
	uv build

image:
	docker build -t bibliotheca/$(notdir $(CURDIR)):dev .

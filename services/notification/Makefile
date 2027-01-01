.PHONY: dev test lint build image

dev: ## Start local dependencies, then run the service
	docker compose -f compose.dev.yml up -d --wait
	set -a; [ -f .env ] && . ./.env; set +a; ./gradlew bootRun

test: ## Unit and integration tests (Testcontainers needs Docker)
	./gradlew test

lint: ## Formatting check
	./gradlew spotlessCheck

build: ## Compile, test and package
	./gradlew build

image: ## Build the container image
	docker build --build-context contracts=../../contracts --build-context platform=../platform \
	  -t bibliotheca/$(notdir $(CURDIR)):dev .

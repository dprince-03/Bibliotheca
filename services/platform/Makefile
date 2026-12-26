.PHONY: dev test lint build publish-local

dev: ## A library has nothing to run: see README.md for how a service uses it
	@echo "platform is a library. Run a service that uses it, or make test."

test: ## Unit and integration tests (Testcontainers needs Docker)
	./gradlew test

lint: ## Formatting check
	./gradlew spotlessCheck

build: ## Compile, test and package the jar
	./gradlew build

publish-local: ## Put this version in ~/.m2, for a service build on this machine
	./gradlew publishToMavenLocal

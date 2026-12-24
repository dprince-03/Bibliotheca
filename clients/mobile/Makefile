.PHONY: dev test lint build

dev: ## Install the debug build on a running emulator or device
	./gradlew :androidApp:installDebug

test:
	./gradlew :shared:allTests

lint:
	./gradlew :androidApp:lint

build:
	./gradlew :androidApp:assembleDebug

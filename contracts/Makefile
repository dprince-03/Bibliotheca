.PHONY: lint breaking test build

lint: ## Protobuf style and OpenAPI validity
	buf lint
	npx --yes @redocly/cli@2 lint --skip-rule=operation-4xx-response --skip-rule=no-empty-servers openapi/*/v1.yaml

breaking: ## Fails on a breaking change against main
	buf breaking --against '../.git#branch=main,subdir=contracts'

test: lint breaking

build:
	buf build

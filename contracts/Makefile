.PHONY: lint names breaking test build

lint: names ## Protobuf style, OpenAPI validity and event and job names
	buf lint
	npx --yes @redocly/cli@2 lint --skip-rule=operation-4xx-response --skip-rule=no-empty-servers openapi/*/v1.yaml

names: ## Topic and queue names: in the contracts, the docs and service code
	cd ../scripts && go run ./cmd/contractcheck -root ..

breaking: ## Fails on a breaking change against main
	buf breaking --against '../.git#branch=main,subdir=contracts'

test: lint breaking

build:
	buf build

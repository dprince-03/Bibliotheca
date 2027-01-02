.PHONY: dev test lint build image

ENVOY := envoyproxy/envoy:v1.40.2
GO := golang:1.26-alpine

dev: ## Run the gateway with its rate-limit service on port 8080, and the admin gateway on 8081 (the services it routes to must be reachable by name)
	docker compose -f compose.dev.yml up

test: lint ## Run the gateway tests in test/ against a real Envoy, rate-limit service and Redis
	./test/run.sh

lint: ## Validate the configuration, and format and vet the test code
	docker run --rm -v $(CURDIR)/envoy.yaml:/etc/envoy/envoy.yaml:ro $(ENVOY) --mode validate -c /etc/envoy/envoy.yaml
	docker run --rm -v $(CURDIR)/admin.yaml:/etc/envoy/admin.yaml:ro -v $(CURDIR)/admin-addresses.yaml:/etc/envoy/admin/addresses.yaml:ro $(ENVOY) --mode validate -c /etc/envoy/admin.yaml
	docker run --rm -v $(CURDIR)/test:/src:ro -w /src -e CGO_ENABLED=0 $(GO) sh -c 'test -z "$$(gofmt -l .)" || { gofmt -l .; exit 1; }; go vet ./...'

build: lint

image:
	docker build -t bibliotheca/gateway:dev .

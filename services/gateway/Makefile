.PHONY: dev test lint build image

ENVOY := envoyproxy/envoy:v1.40.2

dev: ## Run the gateway locally (the services it routes to must be reachable by name)
	docker run --rm -p 127.0.0.1:8080:8080 -v $(CURDIR)/envoy.yaml:/etc/envoy/envoy.yaml:ro $(ENVOY) -c /etc/envoy/envoy.yaml

test: lint

lint: ## Validate the configuration
	docker run --rm -v $(CURDIR)/envoy.yaml:/etc/envoy/envoy.yaml:ro $(ENVOY) --mode validate -c /etc/envoy/envoy.yaml

build: lint

image:
	docker build -t bibliotheca/gateway:dev .

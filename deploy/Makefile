.PHONY: lint test build local

SERVICES := $(notdir $(wildcard services/*))

lint: ## helm lint and render every service against every environment
	@for s in $(SERVICES); do for e in local staging production; do \
	  helm lint charts/service --quiet -f services/$$s/values.yaml -f environments/$$e/values.yaml --set image.tag=lint >/dev/null || { echo "lint failed: $$s $$e"; exit 1; }; \
	done; done; echo "helm lint passed for $(words $(SERVICES)) services"

test: lint

build:
	helm package charts/service -d build/

local: ## Install one service into the local kind cluster: make local SERVICE=borrow
	helm upgrade --install $(SERVICE) charts/service -n bibliotheca --create-namespace \
	  -f services/$(SERVICE)/values.yaml -f environments/local/values.yaml

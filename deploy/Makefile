.PHONY: lint test build local local-platform local-images local-up local-smoke

SERVICES := $(notdir $(wildcard services/*))

lint: ## helm lint and render every service against every environment
	@for s in $(SERVICES); do for e in local staging production; do \
	  helm lint charts/service --quiet -f services/$$s/values.yaml -f environments/$$e/values.yaml --set image.tag=lint >/dev/null || { echo "lint failed: $$s $$e"; exit 1; }; \
	done; done; echo "helm lint passed for $(words $(SERVICES)) services"

test: lint

build:
	helm package charts/service -d build/

# The local kind cluster (deploy/local/README.md). Every command names its context.
CONTEXT ?= kind-bibliotheca
CLUSTER ?= bibliotheca
# The services built so far, in slice order. Add one when it is built.
LOCAL_SERVICES ?= gateway audit
# Installed too, but run from another service's image: gateway-admin from gateway's.
LOCAL_EXTRAS ?= gateway-admin

local-platform: ## Dependencies, tracing and stand-ins on the local cluster
	./local/up.sh

local-images: ## Build the local services' images and load them into kind
	@for s in $(LOCAL_SERVICES); do \
	  $(MAKE) -C ../services/$$s image && kind load docker-image --name $(CLUSTER) bibliotheca/$$s:dev || exit 1; \
	done

local: ## Install or update one service on the local cluster: make local SERVICE=audit
	@test -n "$(SERVICE)" || { echo "usage: make local SERVICE=<name>"; exit 1; }
	helm upgrade --install $(SERVICE) charts/service --kube-context $(CONTEXT) -n bibliotheca \
	  -f services/$(SERVICE)/values.yaml -f environments/local/values.yaml \
	  $(if $(wildcard environments/local/services/$(SERVICE).yaml),-f environments/local/services/$(SERVICE).yaml)
	@# The image tag is always dev, so restart to pick up a newly loaded image.
	kubectl --context $(CONTEXT) -n bibliotheca rollout restart deployment/$(SERVICE)
	kubectl --context $(CONTEXT) -n bibliotheca rollout status deployment/$(SERVICE) --timeout=5m

local-up: local-platform local-images ## Everything: platform, images, then every local service
	@for s in $(LOCAL_SERVICES) $(LOCAL_EXTRAS); do $(MAKE) local SERVICE=$$s || exit 1; done

local-smoke: ## Check slice 0 end to end on the local cluster
	cd ../scripts && go run ./cmd/smoke

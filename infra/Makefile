.PHONY: lint test build local local-down

TF ?= tofu
ROOTS := environments/local $(wildcard modules/*)

lint: ## Formatting and validation of every root and module
	$(TF) fmt -check -recursive
	@for d in $(ROOTS); do (cd $$d && $(TF) init -backend=false -input=false >/dev/null && $(TF) validate -no-color) || exit 1; done

test: lint

build: lint

local: ## Create the local kind cluster (APPROVE=yes skips the prompt)
	cd environments/local && $(TF) init -input=false && $(TF) apply $(if $(APPROVE),-auto-approve)

local-down: ## Delete the local cluster and everything in it (APPROVE=yes skips the prompt)
	cd environments/local && $(TF) destroy $(if $(APPROVE),-auto-approve)

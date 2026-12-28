#!/usr/bin/env bash
# Sets up everything on the local kind cluster except the services themselves: namespaces,
# secrets with new random passwords, the shared dependencies, tracing, and the stand-ins.
# Safe to run again: it keeps existing secrets and data. See deploy/local/README.md.
set -euo pipefail

here="$(cd "$(dirname "$0")" && pwd)"
repo="$(cd "$here/../.." && pwd)"
context="${KUBE_CONTEXT:-kind-bibliotheca}"
# Each PostgreSQL service gets its own database and role. Add a service here when it is built.
databases=(audit)

# Every command names the local context, so this never touches another cluster.
k() { kubectl --context "$context" "$@"; }

if ! kubectl config get-contexts -o name | grep -qx "$context"; then
  echo "No kubectl context $context. Create the cluster first: make -C infra local" >&2
  exit 1
fi

# A new random secret, unless it already exists (the databases keep the first password).
secret() { # namespace name key=value-command...
  local ns=$1 name=$2; shift 2
  if k -n "$ns" get secret "$name" >/dev/null 2>&1; then return; fi
  local args=()
  for pair in "$@"; do args+=("--from-literal=$pair"); done
  k -n "$ns" create secret generic "$name" "${args[@]}" >/dev/null
  echo "made secret $ns/$name"
}
password() { head -c 24 /dev/urandom | od -An -tx1 | tr -d ' \n'; }

# Config maps made from files kept elsewhere in the repository.
configmap() { # namespace name --from-file=...
  local ns=$1 name=$2; shift 2
  k -n "$ns" create configmap "$name" "$@" --dry-run=client -o yaml | k apply -f - >/dev/null
}

k apply -f "$here/namespaces.yaml" >/dev/null

secret platform postgres-admin "password=$(password)"
secret platform mongodb-admin "password=$(password)"
secret platform rabbitmq-admin "password=$(password)"
for db in "${databases[@]}"; do
  secret bibliotheca "$db-secrets" "DATABASE_PASSWORD=$(password)"
done

configmap observability otel-collector-config \
  --from-file=collector.yaml="$repo/deploy/otel/collector.yaml" \
  --from-file=collector-local.yaml="$repo/deploy/otel/collector-local.yaml"
configmap bibliotheca gateway-ratelimit-config \
  --from-file=config.yaml="$repo/services/gateway/ratelimit/config.yaml"
jwks="$(cd "$repo/scripts" && go run ./cmd/devauth jwks -key "$here/.dev/signing-key.pem")"
configmap bibliotheca auth-dev-jwks --from-literal=jwks.json="$jwks"

k apply -f "$here/platform" -f "$here/observability" -f "$here/stand-ins" >/dev/null
# Config maps are read at start: restart what reads them, in case they changed.
k -n observability rollout restart deployment/otel-collector >/dev/null
k -n bibliotheca rollout restart deployment/auth-dev deployment/ratelimit >/dev/null

echo "waiting for the dependencies (the first run pulls images; a few minutes)"
for s in postgres mongodb kafka rabbitmq; do k -n platform rollout status "statefulset/$s" --timeout=10m; done
k -n platform rollout status deployment/redis --timeout=5m
for d in otel-collector tempo grafana; do k -n observability rollout status "deployment/$d" --timeout=5m; done
for d in auth-dev ratelimit; do k -n bibliotheca rollout status "deployment/$d" --timeout=5m; done

# Databases and roles, made once. The role's password is the one in <service>-secrets.
for db in "${databases[@]}"; do
  pass="$(k -n bibliotheca get secret "$db-secrets" -o jsonpath='{.data.DATABASE_PASSWORD}' | base64 -d)"
  k -n platform exec -i postgres-0 -- psql -v ON_ERROR_STOP=1 -q -U postgres \
    -v name="$db" -v pass="$pass" >/dev/null <<'SQL'
select format('create role %I login password %L', :'name', :'pass')
  where not exists (select from pg_roles where rolname = :'name') \gexec
select format('create database %I owner %I', :'name', :'name')
  where not exists (select from pg_database where datname = :'name') \gexec
SQL
  echo "database $db is ready"
done

echo "platform ready. Grafana: http://localhost:3300"

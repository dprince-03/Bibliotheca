#!/bin/sh
# Runs the gateway tests: start the gateway and its neighbours, run the tests,
# then stop the rate-limit service and check requests still get through.
# Needs only Docker.
set -eu
cd "$(dirname "$0")/.."

compose="docker compose -f compose.test.yml -p gateway-test"
status=0
cleanup() {
	if [ "$status" -ne 0 ]; then $compose logs --tail 40 envoy admin admin-elsewhere ratelimit search; fi
	$compose down -v --remove-orphans >/dev/null 2>&1 || true
}
trap cleanup EXIT

$compose up -d redis ratelimit envoy admin admin-elsewhere search audit
$compose run --rm --use-aliases tests go test -count=1 -v ./... || status=$?
if [ "$status" -eq 0 ]; then
	# Restart Envoy too: the next run signs with a new key, and Envoy keeps
	# the old key set for 10 minutes. It also checks that the gateway starts
	# with the limiter already down.
	$compose stop ratelimit
	$compose restart envoy admin admin-elsewhere
	$compose run --rm --use-aliases -e RATELIMIT_DOWN=1 tests go test -count=1 -v -run '^TestFailOpenWhenTheLimiterIsDown$' ./... || status=$?
fi
exit "$status"

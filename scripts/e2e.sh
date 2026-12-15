#!/usr/bin/env bash
# Builds the three service images from their Dockerfiles, then runs the end-to-end
# tests (module e2e-tests, profile e2e) against them. `docker build` honours
# .dockerignore and reuses BuildKit's layer cache, so a rebuild after a code
# change only recompiles; CI builds the same tags with its own cache.
#
# Behind a TLS-intercepting proxy on loopback (HTTPS_PROXY=http://127.0.0.1:…,
# e.g. a cloud agent session) the build container cannot reach Maven Central on
# its own. The images are then built on the host network, with the proxy as a
# build arg and its CA (PROXY_CA_FILE, default SSL_CERT_FILE) as a build secret;
# scripts/docker-proxy.sh, sourced by the Dockerfiles, uses them.
#
# Usage:
#   scripts/e2e.sh [extra mvn args]
set -euo pipefail

cd "$(dirname "$0")/.."

build_args=()
case "${HTTPS_PROXY:-}" in
  http://127.0.0.1:*|http://localhost:*)
    ca="${PROXY_CA_FILE:-${SSL_CERT_FILE:-}}"
    if [[ -n "$ca" && -f "$ca" ]]; then
      build_args=(--network host --build-arg "HTTPS_PROXY=$HTTPS_PROXY" --secret "id=proxy_ca,src=$ca")
    fi
    ;;
esac

for service in ledger-service payment-service risk-service; do
  docker build -q "${build_args[@]}" -f "$service/Dockerfile" -t "ledgerflow/$service:e2e" . > /dev/null
done

./mvnw -B verify -Pe2e -pl e2e-tests -am "$@"

#!/usr/bin/env bash
# Runs rls_test.sql against a throwaway PostgreSQL 17 container.
set -euo pipefail
cd "$(dirname "$0")/.."
docker run --rm -e POSTGRES_PASSWORD=test -v "$PWD/schema.sql:/schema.sql:ro" -v "$PWD/test/rls_test.sql:/rls_test.sql:ro" \
  postgres:17-alpine sh -c 'docker-entrypoint.sh postgres >/dev/null 2>&1 & until pg_isready -q -U postgres; do sleep 0.5; done; psql -q -U postgres -f /rls_test.sql'

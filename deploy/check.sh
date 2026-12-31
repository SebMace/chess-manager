#!/usr/bin/env bash
# Starts the deployed application from an empty database, checks it, then throws everything away.
# It runs under its own Compose project: neither the development database nor a real deployment is touched.
set -euo pipefail
cd "$(dirname "$0")"

export POSTGRES_PASSWORD="$(openssl rand -hex 16)" # throwaway, for this run only
compose() { docker compose --project-name chess-manager-check -f compose.yaml -f compose.check.yaml "$@"; }
api=http://127.0.0.1:18080/api

fail() {
    echo "FAIL: $1" >&2
    compose logs --tail 40 backend >&2 || true
    exit 1
}

# Whatever happens, the containers and the data of this run are removed.
trap 'compose down --volumes >/dev/null 2>&1 || true' EXIT
compose up --detach --build || fail "the application does not start"

for attempt in $(seq 1 60); do
    curl --silent --fail --output /dev/null "$api/games" && break
    [ "$attempt" = 60 ] && fail "the application does not answer"
    sleep 2
done

[ "$(curl --silent --fail "$api/games")" = "[]" ] || fail "a new database holds games"
[ "$(curl --silent --fail "$api/clubs?committee=45")" = "[]" ] || fail "demonstration clubs are there"

echo "OK: the application starts from an empty database, without demonstration data"

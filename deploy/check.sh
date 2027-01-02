#!/usr/bin/env bash
# Starts the deployed application from an empty database, checks it, then throws everything away.
# It runs under its own Compose project: neither the development database nor a real deployment is touched.
# With --keep, it then waits, so that the application can be tried in a browser on this machine.
set -euo pipefail
cd "$(dirname "$0")"

# Older versions ignore "!override" in compose.check.yaml: the proxy would be published on every interface.
needed=2.24.4
found=$(docker compose version --short)
if [ "$(printf '%s\n' "$needed" "${found#v}" | sort -V | head -n 1)" != "$needed" ]; then
    echo "FAIL: Docker Compose $needed or later is needed, found $found" >&2
    exit 1
fi

work=$(mktemp -d)
export POSTGRES_PASSWORD="$(openssl rand -hex 16)" # throwaway, like the access password below
export SITE_ADDRESS=":80" BASE_PATH="/chessmanager" USERS_FILE="$work/users"
user=visitor
password="$(openssl rand -hex 8)"
compose() { docker compose --project-name chess-manager-check -f compose.yaml -f compose.check.yaml "$@"; }
site=http://127.0.0.1:18080$BASE_PATH

fail() {
    echo "FAIL: $1" >&2
    compose logs --tail 40 >&2 || true
    exit 1
}
status() { curl --silent --output /dev/null --write-out '%{http_code}' "$@"; }
with_password() { curl --silent --fail --user "$user:$password" "$@"; }

trap 'compose down --volumes >/dev/null 2>&1 || true; rm -rf "$work"' EXIT
hash=$(docker run --rm caddy:2 caddy hash-password --plaintext "$password")
echo "$user $hash" > "$USERS_FILE"
compose up --detach --build || fail "the application does not start"

for attempt in $(seq 1 60); do
    with_password --output /dev/null "$site/api/games" && break
    [ "$attempt" = 60 ] && fail "the application does not answer"
    sleep 2
done

[ "$(status "$site/")" = 401 ] || fail "the screens are open without a password"
[ "$(status "$site/api/games")" = 401 ] || fail "the API is open without a password"
[ "$(status --user "$user:wrong" "$site/api/games")" = 401 ] || fail "a wrong password is accepted"

root=http://127.0.0.1:18080
[ "$(status --write-out '%{http_code} %header{location}' "$root/")" = "308 $BASE_PATH/" ] ||
    fail "the root of the site does not lead to the application"
[ "$(status "$root/elsewhere")" = 404 ] || fail "another path of the site is served"

[ "$(with_password "$site/api/games")" = "[]" ] || fail "a new database holds games"
[ "$(with_password "$site/api/clubs?committee=45")" = "[]" ] || fail "demonstration clubs are there"
with_password --header 'Content-Type: application/json' \
    --data '{"moves":[],"from":"e2","to":"e4","promotion":"NONE"}' "$site/api/games/moves" |
    grep -q '"san":"e4"' || fail "a move cannot be entered"

with_password "$site/" | grep -q "<base href=\"$BASE_PATH/\">" || fail "the screens are not built for the path"
with_password "$site/games" | grep -q '<app-root>' || fail "reloading a screen loses the application"
with_password "$site/chessboard/pieces/standard.svg" | grep -q '<svg' || fail "the pieces are missing"

# Each new password costs close to a second of one core: a flood must not take the whole server.
[ "$(docker inspect --format '{{.HostConfig.NanoCpus}}' "$(compose ps -q proxy)")" = 1000000000 ] ||
    fail "the proxy is not limited to one core"

# The administrator creates an account on the server, beside the application that is serving (ADR 0047).
created=$(compose run --rm --no-deps -T backend --create-account=visitor) || fail "an account cannot be created"
grep -q '^Password of visitor: ' <<<"$created" || fail "the password of the new account is not shown"

for service in backend postgres; do
    docker ps --filter label=com.docker.compose.project=chess-manager-check \
        --filter "label=com.docker.compose.service=$service" --format '{{.Ports}}' |
        grep -q -- '->' && fail "$service can be reached without the proxy"
done

echo "OK: the application is served under $BASE_PATH/ behind a password, from an empty database"

if [ "${1:-}" = --keep ]; then
    echo "Open $site/ with the name '$user' and the password '$password', then press Enter to stop."
    read -r
fi

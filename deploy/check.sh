#!/usr/bin/env bash
# Starts the deployed application from an empty database, checks it, then throws everything away.
# It runs under its own Compose project: neither the development database nor a real deployment is touched.
# With --keep, it then waits, so that the application can be tried in a browser on this machine.
set -euo pipefail
cd "$(dirname "$0")"
. ./sign-in.sh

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
# Which password is asked for: "Basic ..." by the proxy, nothing by the application, which asks to sign in.
asked_by() { curl --silent --output /dev/null --write-out '%header{www-authenticate}' "$@"; }
jar="$work/cookies"
# Behind both: the password of the proxy, then the session of the application.
# Read an answer in full before searching it: "grep -q" leaves a pipe early, which can make curl fail.
signed_in() {
    curl --silent --fail --user "$user:$password" --cookie "$jar" --cookie-jar "$jar" \
        --header "X-XSRF-TOKEN: $(token_of "$jar")" "$@"
}

trap 'compose down --volumes >/dev/null 2>&1 || true; rm -rf "$work"' EXIT
hash=$(docker run --rm caddy:2 caddy hash-password --plaintext "$password")
echo "$user $hash" > "$USERS_FILE"
compose up --detach --build || fail "the application does not start"

for attempt in $(seq 1 60); do
    [ "$(status --user "$user:$password" "$site/api/session")" = 401 ] && break
    [ "$attempt" = 60 ] && fail "the application does not answer"
    sleep 2
done

[ "$(status "$site/")" = 401 ] || fail "the screens are open without a password"
[[ "$(asked_by "$site/api/games")" == Basic* ]] || fail "the API is open without a password"
[ "$(status --user "$user:wrong" "$site/")" = 401 ] || fail "a wrong password is accepted"
[ "$(status --user "$user:$password" "$site/api/games")" = 401 ] || fail "the API is open without signing in"

# The administrator creates an account on the server, beside the application that is serving (ADR 0047).
created=$(compose run --rm --no-deps -T backend --create-account=visitor) || fail "an account cannot be created"
account=$(sed -n 's/^Password of visitor: //p' <<<"$created")
[ -n "$account" ] || fail "the password of the new account is not shown"
renewed=$(compose run --rm --no-deps -T backend --renew-password=visitor) || fail "a password cannot be renewed"
account=$(sed -n 's/^Password of visitor: //p' <<<"$renewed")
[ -n "$account" ] || fail "the new password is not shown"
[ "$(sign_in "$site" "$jar" visitor "$account" --user "$user:$password")" = 204 ] || fail "the account cannot sign in"

# A game kept before accounts existed belongs to nobody: the administrator gives it to an account (ADR 0047).
in_database() { compose exec -T postgres psql --no-psqlrc --tuples-only --no-align --username chess_manager \
    --dbname chess_manager --set ON_ERROR_STOP=1 --command "$1"; }
in_database "INSERT INTO game (id, pgn) VALUES (gen_random_uuid(), E'[White \"Orpheline\"]\\n[Black \"Essai\"]\\n[Result \"*\"]\\n\\n1. e4 *')" >/dev/null
[ "$(signed_in "$site/api/games")" = "[]" ] || fail "a game without an owner is shown"
export COMPOSE_PROJECT_NAME=chess-manager-check
! BEFORE_ATTACHING="$work" ./attach-games.sh nobody >"$work/attach" 2>&1 || fail "games are given to an unknown account"
grep -q "There is no account nobody" "$work/attach" || fail "the unknown account is not named"
BEFORE_ATTACHING="$work" ./attach-games.sh Visitor >"$work/attach" 2>&1 || { cat "$work/attach" >&2; fail "games cannot be attached"; }
grep -q '^Games: 1, without an owner before: 1, now: 0$' "$work/attach" || fail "the games are not counted"
grep -q 'Orpheline' <<<"$(signed_in "$site/api/games")" || fail "the attached game is not shown to its owner"
[ -n "$(find "$work" -name '*-before-attaching-*.dump' -perm 600)" ] || fail "the database is not exported first"
in_database "DELETE FROM game" >/dev/null

# Guessing is slowed down, whatever address the visitor claims to come from.
guess="$work/guess"
for attempt in 1 2 3 4 5 6; do
    answer=$(sign_in "$site" "$guess" intrus wrong --user "$user:$password" --header "X-Forwarded-For: 203.0.113.$attempt")
done
[ "$answer" = 429 ] || fail "repeated sign-in attempts are not slowed down"

root=http://127.0.0.1:18080
[ "$(status --write-out '%{http_code} %header{location}' "$root/")" = "308 $BASE_PATH/" ] ||
    fail "the root of the site does not lead to the application"
[ "$(status "$root/elsewhere")" = 404 ] || fail "another path of the site is served"

[ "$(signed_in "$site/api/games")" = "[]" ] || fail "a new database holds games"
for route in "clubs?committee=45" competitions; do
    [ "$(status --user "$user:$password" --cookie "$jar" "$site/api/$route")" = 403 ] ||
        fail "clubs or competitions are open"
done
entered=$(signed_in --header 'Content-Type: application/json' \
    --data '{"moves":[],"from":"e2","to":"e4","promotion":"NONE"}' "$site/api/games/moves")
grep -q '"san":"e4"' <<<"$entered" || fail "a move cannot be entered"

grep -q "<base href=\"$BASE_PATH/\">" <<<"$(signed_in "$site/")" || fail "the screens are not built for the path"
grep -q '<app-root>' <<<"$(signed_in "$site/games")" || fail "reloading a screen loses the application"
grep -q '<svg' <<<"$(signed_in "$site/chessboard/pieces/standard.svg")" || fail "the pieces are missing"

# Each new password costs close to a second of one core: a flood must not take the whole server.
[ "$(docker inspect --format '{{.HostConfig.NanoCpus}}' "$(compose ps -q proxy)")" = 1000000000 ] ||
    fail "the proxy is not limited to one core"

for service in backend postgres; do
    docker ps --filter label=com.docker.compose.project=chess-manager-check \
        --filter "label=com.docker.compose.service=$service" --format '{{.Ports}}' |
        grep -q -- '->' && fail "$service can be reached without the proxy"
done

echo "OK: the application is served under $BASE_PATH/ behind a password and a sign-in, from an empty database"

if [ "${1:-}" = --keep ]; then
    echo "Open $site/ with the name '$user' and the password '$password',"
    echo "sign in as 'visitor' with the password '$account', then press Enter to stop."
    read -r
fi

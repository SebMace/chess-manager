#!/usr/bin/env bash
# Installs the application for real, as on a new server, from a copy of the repository, then throws it
# away. "localhost" gets a certificate from Caddy's own authority. It needs ports 80 and 443 to be free.
set -euo pipefail
cd "$(dirname "$0")/.."
. deploy/sign-in.sh

work=$(mktemp -d)
project=chess-manager-install-test
as_root() { if [ "$(id -u)" = 0 ]; then "$@"; else sudo "$@"; fi; }
copy="$work/repository"
install() { as_root env COMPOSE_PROJECT_NAME=$project BACKUP_CRON_FILE="$work/cron" "$copy/deploy/install.sh" "$@"; }
fail() {
    echo "FAIL: $1" >&2
    exit 1
}
cleanup() {
    [ ! -f "$copy/deploy/.env" ] ||
        as_root env COMPOSE_PROJECT_NAME=$project docker compose --file "$copy/deploy/compose.yaml" down --volumes >/dev/null 2>&1 || true
    as_root rm -rf "$work"
}
trap cleanup EXIT
# The installation needs ports 80 and 443: when it fails, says what holds them.
who_listens() {
    as_root ss --all --tcp --numeric --processes '( sport = :80 or sport = :443 )' >&2 || true
    docker ps --all --format '{{.Names}} {{.Status}} {{.Ports}}' >&2 || true
}

# The files as they are in the working tree, without the secrets that git ignores.
mkdir "$copy"
git ls-files --cached --others --exclude-standard -z | xargs -0 -I{} cp --parents {} "$copy/"

! install "http://localhost" alice >"$work/refused" 2>&1 || fail "an address that sends passwords in clear is accepted"
grep -q "the domain alone" "$work/refused" || fail "the refusal does not say why"

# Published on 127.0.0.1 only: some CI runners already listen on 127.0.0.2:443, which makes publishing on
# every address fail. The ports a server publishes are checked first, then narrowed in the copy.
for port in 80 443; do
    grep -qF -- "- '$port:$port'" "$copy/deploy/compose.yaml" || fail "the proxy does not publish port $port"
    sed -i "s/- '$port:$port'/- '127.0.0.1:$port:$port'/" "$copy/deploy/compose.yaml"
done
# The password printed by a failed installation stays out of the log.
install localhost alice >"$work/first" 2>&1 ||
    { grep -v '^Password of ' "$work/first" | tail -30 >&2; who_listens; fail "the installation fails"; }
password=$(sed -n 's/^Password of alice: //p' "$work/first")
[ "${#password}" -ge 20 ] || fail "no long password is given for the first access"
# Shown last: a long build would scroll it away, and a failed one would leave it unseen.
tail -n 3 "$work/first" | grep -q '^Password of alice: ' || fail "the password is not shown at the end"
[ "$(as_root stat -c %a "$copy/deploy/.env")" = 600 ] || fail "others can read the secrets"
[ "$(as_root stat -c %a "$copy/deploy/users")" = 600 ] || fail "others can read the accesses"

site=https://localhost/chessmanager
status() { curl --silent --insecure --output /dev/null --write-out '%{http_code}' "$@"; }
for attempt in $(seq 1 60); do
    [ "$(status --user "alice:$password" "$site/api/session")" = 401 ] && break
    [ "$attempt" = 60 ] && fail "the application does not answer over HTTPS"
    sleep 2
done
[ "$(status "$site/api/games")" = 401 ] || fail "the API is open without a password"

# Over HTTPS, the cookies of the session are only ever sent back over HTTPS.
as_root env COMPOSE_PROJECT_NAME=$project docker compose --file "$copy/deploy/compose.yaml" \
    run --rm --no-deps -T backend --create-account=alice >"$work/account" 2>"$work/account.log" ||
    { tail -30 "$work/account.log" >&2; fail "an account cannot be created"; }
account=$(sed -n 's/^Password of alice: //p' "$work/account")
[ "$(sign_in "$site" "$work/cookies" alice "$account" --insecure --user "alice:$password" \
    --dump-header "$work/headers")" = 204 ] || fail "the account cannot sign in over HTTPS"
for cookie in JSESSIONID XSRF-TOKEN; do
    grep -i "^set-cookie: $cookie=" "$work/headers" | grep -qi '; secure' || fail "the $cookie cookie is not Secure"
done

# Running it again keeps the secrets and the accesses, and schedules the backups once they are set up.
secrets=$(as_root cat "$copy/deploy/.env" "$copy/deploy/users")
[ ! -e "$work/cron" ] || fail "backups are scheduled without their settings"
as_root touch "$copy/deploy/.env.backup"
install localhost alice >"$work/second" 2>&1 || { tail -30 "$work/second" >&2; fail "a second run fails"; }
[ "$(as_root cat "$copy/deploy/.env" "$copy/deploy/users")" = "$secrets" ] || fail "a second run changes the secrets"
grep -q "root $copy/deploy/backup.sh" "$work/cron" || fail "the backups are not scheduled"

# A second person gets their own access, which works at once.
as_root env COMPOSE_PROJECT_NAME=$project "$copy/deploy/add-user.sh" bruno >"$work/bruno" 2>&1 || fail "no access can be added"
second=$(sed -n 's/^Password of bruno: //p' "$work/bruno")
for attempt in $(seq 1 30); do
    [ "$(status --user "bruno:$second" "$site/")" = 200 ] && break
    [ "$attempt" = 30 ] && fail "the added access does not open"
    sleep 1
done
! as_root env COMPOSE_PROJECT_NAME=$project "$copy/deploy/add-user.sh" bruno >/dev/null 2>&1 ||
    fail "a name can be given two accesses"

echo "OK: one command installs the application behind HTTPS, a password and a sign-in"

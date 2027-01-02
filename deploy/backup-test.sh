#!/usr/bin/env bash
# Backs up a real database to a stand-in for the object storage, destroys it, restores it and compares.
# It runs under its own Compose project and throws everything away. It needs age.
set -euo pipefail
cd "$(dirname "$0")"
. ./sign-in.sh

work=$(mktemp -d)
export COMPOSE_PROJECT_NAME=chess-manager-backup-test
export POSTGRES_PASSWORD="$(openssl rand -hex 16)" SITE_ADDRESS=":80" BASE_PATH="/chessmanager" USERS_FILE="$work/users"
export BACKUP_SETTINGS="$work/settings" # never the settings of a real server
password="$(openssl rand -hex 8)"
compose() { docker compose -f compose.yaml -f compose.check.yaml "$@"; }
api=http://127.0.0.1:18080$BASE_PATH/api
site=http://127.0.0.1:18080$BASE_PATH
jar="$work/cookies"
account=""
game() {
    curl --silent --fail --user "visitor:$password" --cookie "$jar" --cookie-jar "$jar" \
        --header "X-XSRF-TOKEN: $(token_of "$jar")" "$@"
}

fail() {
    echo "FAIL: $1" >&2
    exit 1
}
cleanup() {
    compose down --volumes >/dev/null 2>&1 || true
    docker rm --force backup-test-storage >/dev/null 2>&1 || true
    [ -z "${pings:-}" ] || kill "$pings" 2>/dev/null || true
    rm -rf "$work"
}
trap cleanup EXIT

start_application() {
    compose up --detach --build >"$work/build" 2>&1 || { tail -40 "$work/build" >&2; fail "the application does not start"; }
    for attempt in $(seq 1 60); do
        [ "$(curl --silent --output /dev/null --write-out '%{http_code}' --user "visitor:$password" "$api/session")" = 401 ] &&
            break
        [ "$attempt" = 60 ] && fail "the application does not answer"
        sleep 2
    done
    # The account is created once, and then restored with the rest of the database.
    [ -n "$account" ] || account=$(compose run --rm --no-deps -T backend --create-account=visitor |
        sed -n 's/^Password of visitor: //p')
    rm -f "$jar"
    [ "$(sign_in "$site" "$jar" visitor "$account" --user "visitor:$password")" = 204 ] || fail "nobody can sign in"
}
# Every line of every row, in a stable order: a PGN spans several lines. "\restrict" carries a random word.
data() {
    compose exec -T postgres pg_dump --username chess_manager --data-only --inserts chess_manager |
        grep -v -e '^\\' -e '^--' -e '^$' | sort
}

# A stand-in for the object storage, which checks the signature of every request.
mkdir -p "$work/storage/backups" "$work/alerts"
# As the current user, so that what it writes can be thrown away afterwards.
docker run --detach --name backup-test-storage --user "$(id -u):$(id -g)" --publish 127.0.0.1:18090:8080 --volume "$work/storage:/data" \
    rclone/rclone:1.76.1 serve s3 --auth-key test-key,test-secret --addr :8080 /data >/dev/null
# A stand-in for the service that raises the alert: it only records what it is told.
touch "$work/alerts/hc"
python3 -m http.server 18091 --bind 127.0.0.1 --directory "$work/alerts" >/dev/null 2>"$work/pings" &
pings=$!
told() { grep -c "GET $1 " "$work/pings" || true; }

age-keygen -o "$work/identity" 2>/dev/null
cat >"$BACKUP_SETTINGS" <<SETTINGS
BACKUP_URL=http://127.0.0.1:18090/backups
BACKUP_REGION=fr-par
BACKUP_ACCESS_KEY=test-key
BACKUP_SECRET_KEY=test-secret
BACKUP_RECIPIENT=$(age-keygen -y "$work/identity")
BACKUP_PING_URL=http://127.0.0.1:18091/hc
SETTINGS

echo "visitor $(docker run --rm caddy:2 caddy hash-password --plaintext "$password")" >"$USERS_FILE"
start_application
game --output /dev/null --header 'Content-Type: application/json' \
    --data '{"moves":["e4","e5"],"white":"Alice Exemple","black":"Bruno Exemple","result":"DRAW"}' "$api/games"
before=$(data)
kept=$(game "$api/games")
grep -q 'Alice Exemple' <<<"$before" || fail "the game to back up is not there"

# A backup leaves the server, encrypted, and its success is told.
./backup.sh || fail "the backup fails"
saved=$(find "$work/storage/backups" -type f -name '*.dump.age')
[ "$(wc -w <<<"$saved")" = 1 ] || fail "the storage does not hold one backup"
head -c 21 "$saved" | grep -q '^age-encryption.org/v1' || fail "the backup is not encrypted"
! grep -q 'Alice Exemple' "$saved" || fail "the backup can be read without the key"
[ "$(told /hc)" = 1 ] || fail "the success is not told"
cp "$saved" "$work/saved.dump.age"

# A backup that the storage refuses is told too.
cp "$BACKUP_SETTINGS" "$work/good-settings"
echo "BACKUP_SECRET_KEY=wrong" >>"$BACKUP_SETTINGS"
! ./backup.sh >"$work/refused" 2>&1 || fail "a refused backup passes for a success"
[ "$(told /hc/fail)" = 1 ] || fail "the refusal is not told"
cp "$work/good-settings" "$BACKUP_SETTINGS"

# A database that holds data is left alone.
! ./restore.sh "$work/saved.dump.age" "$work/identity" >"$work/refusal" 2>&1 || fail "a restore overwrites a database"
grep -q 'not empty' "$work/refusal" || fail "the restore does not say why it is refused"
[ "$(data)" = "$before" ] || fail "a refused restore changes the data"

# The server is lost: the backup rebuilds the data in an empty database.
compose down --volumes >/dev/null 2>&1
./restore.sh "$work/saved.dump.age" "$work/identity" || fail "the restore fails"
[ "$(data)" = "$before" ] || fail "the restored data differ"
start_application
[ "$(game "$api/games")" = "$kept" ] || fail "the restored game is not the one kept"

# Going back to a backup over a database in use: the README commands empty it first.
compose stop backend proxy >/dev/null 2>&1
compose exec -T postgres dropdb --username chess_manager --force chess_manager
compose exec -T postgres createdb --username chess_manager chess_manager
./restore.sh "$work/saved.dump.age" "$work/identity" >/dev/null || fail "the restore over an emptied database fails"
[ "$(data)" = "$before" ] || fail "the data restored over an emptied database differ"

# A backup that cannot be made is told, and nothing is sent.
compose stop postgres >/dev/null 2>&1
! ./backup.sh >"$work/failure" 2>&1 || fail "a backup succeeds without a database"
[ "$(told /hc/fail)" = 2 ] || fail "the failure is not told"
[ "$(find "$work/storage/backups" -type f | wc -l)" = 1 ] || fail "a failed backup sends a file"

echo "OK: the database is backed up encrypted, restored into an empty database, and a failure is told"

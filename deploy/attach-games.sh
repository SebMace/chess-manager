#!/usr/bin/env bash
# Gives the games that have no owner, kept before accounts existed, to an account (ADR 0047). Run it once,
# on the server, after the account has been created. The database is exported first, beside this script.
# Usage: sudo deploy/attach-games.sh USERNAME
set -euo pipefail
[ $# = 1 ] || { echo "Usage: $0 USERNAME" >&2; exit 2; }
cd "$(dirname "$0")"

compose() { docker compose -f compose.yaml "$@"; }
sql() {
    compose exec -T postgres psql --no-psqlrc --quiet --tuples-only --no-align --username chess_manager \
        --dbname chess_manager --set ON_ERROR_STOP=1 --set username="$1"
}

# Usernames are kept without capitals.
account=$(sql "$1" <<<"SELECT id FROM account WHERE username = lower(:'username');")
[ -n "$account" ] || { echo "FAIL: There is no account $1" >&2; exit 1; }

before="${BEFORE_ATTACHING:-$PWD}/chess-manager-before-attaching-$(date -u +%Y-%m-%dT%H%M%SZ).dump"
(umask 077 && compose exec -T postgres pg_dump --username chess_manager --format custom chess_manager >"$before")

sql "$1" <<'SQL'
BEGIN;
SELECT count(*) AS games, count(*) FILTER (WHERE owner_id IS NULL) AS orphans FROM game \gset
UPDATE game SET owner_id = (SELECT id FROM account WHERE username = lower(:'username')) WHERE owner_id IS NULL;
SELECT 'Games: ' || :games || ', without an owner before: ' || :orphans || ', now: '
    || (SELECT count(*) FROM game WHERE owner_id IS NULL);
COMMIT;
SQL
echo "The database as it was before is in $before: delete it once the games are checked."

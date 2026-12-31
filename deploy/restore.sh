#!/usr/bin/env bash
# Rebuilds the database from a backup, into an empty database only (ADR 0043).
# Usage: deploy/restore.sh BACKUP.dump.age PRIVATE_KEY_FILE
set -euo pipefail
[ $# = 2 ] || { echo "Usage: $0 BACKUP.dump.age PRIVATE_KEY_FILE" >&2; exit 2; }
backup=$(realpath "$1") key=$(realpath "$2")
cd "$(dirname "$0")"

compose() { docker compose -f compose.yaml "$@"; }
# The back-end stays stopped: Flyway would create the tables first.
compose up --detach --wait postgres
tables=$(compose exec -T postgres psql --username chess_manager --dbname chess_manager --tuples-only --no-align \
    --command "SELECT count(*) FROM pg_tables WHERE schemaname = 'public'")
if [ "$tables" != 0 ]; then
    echo "FAIL: the database is not empty, nothing is restored" >&2
    exit 1
fi

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
age --decrypt --identity "$key" --output "$work/dump" "$backup"
compose exec -T postgres pg_restore --username chess_manager --dbname chess_manager \
    --exit-on-error --single-transaction --no-owner <"$work/dump"
echo "OK: the database is restored. Start the application: docker compose -f deploy/compose.yaml up -d"

#!/usr/bin/env bash
# Exports the database, encrypts it, sends it to the object storage and tells whether it worked (ADR 0043).
# Run on the server, once a day. It needs age and curl, and reads deploy/.env.backup: see the README.
set -euo pipefail
cd "$(dirname "$0")"

settings=${BACKUP_SETTINGS:-$PWD/.env.backup}
# shellcheck source=/dev/null
. "$settings"
: "${BACKUP_URL:?}" "${BACKUP_REGION:?}" "${BACKUP_ACCESS_KEY:?}" "${BACKUP_SECRET_KEY:?}"
: "${BACKUP_RECIPIENT:?}" "${BACKUP_PING_URL:?}"

# The alert service warns when told of a failure, and also when it is told nothing for a day.
tell() { curl --silent --show-error --fail --max-time 30 --retry 3 --output /dev/null "$1" || true; }
work=$(mktemp -d) # readable by its owner only
finish() {
    status=$?
    rm -rf "$work"
    [ "$status" = 0 ] || tell "$BACKUP_PING_URL/fail"
}
trap finish EXIT

name=chess-manager-$(date -u +%Y-%m-%dT%H%M%SZ).dump.age
# Nothing is sent unless the whole export has been written and encrypted.
docker compose -f compose.yaml exec -T postgres pg_dump --username chess_manager --format custom chess_manager |
    age --recipient "$BACKUP_RECIPIENT" >"$work/$name"

# The keys go through standard input, out of sight of the other processes.
printf 'user = "%s:%s"\n' "$BACKUP_ACCESS_KEY" "$BACKUP_SECRET_KEY" |
    curl --config - --silent --show-error --fail-with-body --max-time 600 \
        --aws-sigv4 "aws:amz:$BACKUP_REGION:s3" \
        --header "x-amz-content-sha256: $(sha256sum "$work/$name" | cut -d' ' -f1)" \
        --upload-file "$work/$name" "$BACKUP_URL/chess-manager/$name"

tell "$BACKUP_PING_URL"
echo "OK: $name is stored"

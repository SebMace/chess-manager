#!/usr/bin/env bash
# Fast checks of the guards around a deployment: nothing is started.
set -euo pipefail
cd "$(dirname "$0")"

work=$(mktemp -d)
trap 'rm -rf "$work"' EXIT
fail() {
    echo "FAIL: $1" >&2
    exit 1
}

# A Compose older than 2.24.4 ignores "!override" and publishes the checked proxy on every interface.
cat > "$work/docker" <<'STUB'
#!/bin/sh
[ "$*" = "compose version --short" ] && echo "$FAKE_COMPOSE" && exit 0
echo "started" >> "$CALLS"
exit 1
STUB
chmod +x "$work/docker"
if FAKE_COMPOSE=2.24.3 CALLS="$work/calls" PATH="$work:$PATH" ./check.sh >"$work/output" 2>&1; then
    fail "check.sh runs with Compose 2.24.3"
fi
grep -q '2\.24\.4' "$work/output" || fail "check.sh does not say which Compose it needs"
[ ! -e "$work/calls" ] || fail "check.sh starts something with Compose 2.24.3"

# No secret, access file or database export can be committed by accident.
for path in .env deploy/.env deploy/.env.bak deploy/.env.prod front-end/.env \
    deploy/.env.backup deploy/users deploy/users.bak chess-manager-backup.key deploy/chess-manager-2026-12-31.dump.age backups/chess.sql deploy/backups/chess.sql deploy/chess.dump; do
    git check-ignore --quiet --no-index "../$path" || fail "$path can be committed"
done
# A migration, or a Java package named after backups, must still be committed.
git check-ignore --quiet --no-index ../src/main/java/backups/Example.java &&
    fail "a Java package named backups would be ignored"
git check-ignore --quiet --no-index ../src/main/resources/db/migration/V999__example.sql &&
    fail "a new migration would be ignored"

# The development database has a public password: only this computer may reach it.
docker compose --file ../compose.yaml config | grep -q 'host_ip: 127.0.0.1' ||
    fail "the development database can be reached from the network"

echo "OK: the guards hold"

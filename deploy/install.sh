#!/usr/bin/env bash
# Installs or updates Chess Manager on an Ubuntu server: tools, secrets, first access, application.
# Run it again at will: it keeps the secrets and the accesses that exist.
# Usage: sudo deploy/install.sh DOMAIN FIRST_NAME
set -euo pipefail
cd "$(dirname "$0")"

fail() {
    echo "FAIL: $1" >&2
    exit 1
}
[ $# = 2 ] || fail "usage: sudo deploy/install.sh DOMAIN FIRST_NAME"
domain=$1 name=$2
# With a scheme or a port, Caddy would serve plain HTTP.
[[ $domain =~ ^[A-Za-z0-9.-]+$ ]] || fail "give the domain alone, such as chess.example.org"
[ "$(id -u)" = 0 ] || fail "run it with sudo"

packages=()
command -v docker >/dev/null || packages+=(docker.io docker-compose-v2 docker-buildx)
command -v age >/dev/null || packages+=(age)
command -v curl >/dev/null || packages+=(curl)
# The security updates of the system install themselves.
dpkg -s unattended-upgrades >/dev/null 2>&1 || packages+=(unattended-upgrades)
command -v cron >/dev/null || packages+=(cron)
if [ ${#packages[@]} != 0 ]; then
    # A new server is often busy updating itself: wait for it.
    apt-get -o DPkg::Lock::Timeout=600 update
    DEBIAN_FRONTEND=noninteractive apt-get -o DPkg::Lock::Timeout=600 install --yes "${packages[@]}"
fi

if [ ! -f .env ]; then
    (
        umask 077
        printf 'SITE_ADDRESS=%s\nPOSTGRES_PASSWORD=%s\n' "$domain" "$(openssl rand -hex 24)" >.env
    )
elif ! grep -qxF "SITE_ADDRESS=$domain" .env; then
    fail "deploy/.env serves another domain: change SITE_ADDRESS there"
fi
chmod 600 .env
access=""
# Shown when the script ends, however it ends: the password is stored nowhere.
trap '[ -z "$access" ] || printf "\n%s\n" "$access"' EXIT
if [ ! -f users ] || ! cut -d' ' -f1 users | grep -qxF -- "$name"; then
    access=$(./add-user.sh "$name")
fi
chmod 600 users

# With the latest fixes of the images it is built from.
docker compose -f compose.yaml build --pull
docker compose -f compose.yaml pull --quiet postgres
docker compose -f compose.yaml up --detach --wait
# Nobody is signed in: 401 is the answer of an application that is ready.
for attempt in $(seq 1 60); do
    answer=$(docker compose -f compose.yaml exec -T proxy \
        wget --server-response --output-document /dev/null http://backend:8080/api/session 2>&1) || true
    grep -q 'HTTP/1.1 401' <<<"$answer" && break
    [ "$attempt" = 60 ] && fail "the application does not answer: docker compose -f deploy/compose.yaml logs"
    sleep 2
done

if [ -f .env.backup ]; then
    chmod 600 .env.backup
    printf '17 3 * * * root %s/backup.sh >>/var/log/chess-manager-backup.log 2>&1\n' "$PWD" \
        >"${BACKUP_CRON_FILE:-/etc/cron.d/chess-manager-backup}"
    echo "Backups are scheduled every night."
else
    echo "Backups are NOT set up: see docs/mise-en-ligne.md."
fi

echo "Chess Manager is at https://$domain/ once the domain points to this server."
echo "To sign in, each person needs an account: docker compose -f deploy/compose.yaml run --rm --no-deps backend --create-account=NAME"

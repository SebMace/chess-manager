#!/usr/bin/env bash
# Gives a person an access, with a password drawn at random and shown once.
# Usage: sudo deploy/add-user.sh NAME
set -euo pipefail
cd "$(dirname "$0")"

name=${1:-}
[[ $name =~ ^[A-Za-z0-9._-]+$ ]] || { echo "Usage: $0 NAME (letters, digits, '.', '_' or '-')" >&2; exit 2; }
umask 077
touch users
if cut -d' ' -f1 users | grep -qxF -- "$name"; then
    echo "FAIL: $name already has an access; remove their line from deploy/users first" >&2
    exit 1
fi

password=$(openssl rand -base64 18)
# Through standard input, out of sight of the other processes.
hash=$(printf '%s\n' "$password" | docker run --rm --interactive caddy:2 caddy hash-password)
echo "$name $hash" >>users
# The proxy reads the accesses when it starts.
if [ -f .env ] && [ -n "$(docker compose -f compose.yaml ps --quiet proxy)" ]; then
    docker compose -f compose.yaml restart proxy >/dev/null
fi

echo "Password of $name: $password"
echo "It is not stored anywhere: copy it now."

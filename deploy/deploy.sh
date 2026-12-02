#!/usr/bin/env bash
# Deploys one image of the Habita server: backs up, points .env at the image, restarts the server
# and checks that it answers. If it doesn't, the previous image is put back.
#
#   ./deploy.sh <full commit SHA>
#
# Run it from /opt/habita on the server. GitHub Actions runs it over SSH with a key that can do
# nothing else (see "Deploying from GitHub Actions" in deploy/README.md), and then the SHA is the
# command the key was given. Only a full 40-character SHA is accepted.
set -euo pipefail

cd "$(dirname "$0")"

sha="${1:-${SSH_ORIGINAL_COMMAND:-}}"
[[ "$sha" =~ ^[0-9a-f]{40}$ ]] || { echo "Give the full 40-character commit SHA to deploy." >&2; exit 2; }

[ -f .env ] || { echo "No .env in $PWD." >&2; exit 1; }
current="$(grep '^HABITA_IMAGE=' .env | head -1 | cut -d= -f2-)"
[ -n "$current" ] || { echo "Set HABITA_IMAGE in .env first, as ghcr.io/<owner>/habita-server:<sha>." >&2; exit 1; }
domain="$(grep '^HABITA_DOMAIN=' .env | head -1 | cut -d= -f2-)"
[ -n "$domain" ] || { echo "HABITA_DOMAIN is missing from .env." >&2; exit 1; }

image="${current%:*}:$sha"
if [ "$image" = "$current" ]; then
    echo "Already running $sha."
    exit 0
fi

# A new version can migrate the database when it starts, so keep a copy first.
sudo ./backup.sh

use_image() {
    sed -i "s|^HABITA_IMAGE=.*|HABITA_IMAGE=$1|" .env
    docker compose pull server
    docker compose up -d server
}

healthy() {
    for _ in $(seq 1 30); do
        if curl -fsS --max-time 5 --resolve "$domain:443:127.0.0.1" "https://$domain/health" > /dev/null 2>&1; then
            return 0
        fi
        sleep 2
    done
    return 1
}

echo "Deploying $image"
use_image "$image"
if healthy; then
    echo "Deployed $sha."
else
    echo "The new server did not answer. Putting $current back." >&2
    use_image "$current"
    exit 1
fi
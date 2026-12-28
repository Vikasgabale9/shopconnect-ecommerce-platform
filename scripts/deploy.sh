#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${COMMERCEFLOW_ENV_FILE:-.env.deploy}"
[[ -f "$ENV_FILE" ]] || { echo "Missing $ENV_FILE. Copy .env.deploy.example and configure secrets." >&2; exit 1; }
if grep -Eq 'REPLACE_WITH|change_this|local_only' "$ENV_FILE"; then
  echo "Refusing deployment: replace every placeholder in $ENV_FILE first." >&2
  exit 1
fi
PROFILE_ARGS=()
if [[ "${ENABLE_MONITORING:-0}" == "1" ]]; then PROFILE_ARGS+=(--profile monitoring); fi
docker compose "${PROFILE_ARGS[@]}" --env-file "$ENV_FILE" -f docker-compose.deploy.yml config --quiet
COMPOSE_PARALLEL_LIMIT=1 docker compose "${PROFILE_ARGS[@]}" --env-file "$ENV_FILE" -f docker-compose.deploy.yml build
docker compose "${PROFILE_ARGS[@]}" --env-file "$ENV_FILE" -f docker-compose.deploy.yml up -d --wait
echo "CommerceFlow is started. Gateway is bound to localhost; configure a TLS reverse proxy before remote access."
docker compose "${PROFILE_ARGS[@]}" --env-file "$ENV_FILE" -f docker-compose.deploy.yml ps

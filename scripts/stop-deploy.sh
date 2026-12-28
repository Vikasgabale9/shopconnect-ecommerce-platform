#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${COMMERCEFLOW_ENV_FILE:-.env.deploy}"
docker compose --env-file "$ENV_FILE" -f docker-compose.deploy.yml down

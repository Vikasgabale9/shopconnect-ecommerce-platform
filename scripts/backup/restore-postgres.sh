#!/usr/bin/env bash
set -euo pipefail
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${COMMERCEFLOW_ENV_FILE:-.env.deploy}"
BACKUP_DIR_ARG="${1:-}"
[[ -n "$BACKUP_DIR_ARG" && -d "$BACKUP_DIR_ARG" ]] || { echo "Usage: $0 <backup-directory-containing-five-dump-files>" >&2; exit 2; }
[[ "${RESTORE_CONFIRM:-}" == "YES" ]] || { echo "DESTRUCTIVE: set RESTORE_CONFIRM=YES after stopping application services and verifying the backup." >&2; exit 3; }
if [[ -f "$BACKUP_DIR_ARG/SHA256SUMS" ]]; then (cd "$BACKUP_DIR_ARG" && sha256sum -c SHA256SUMS); fi
for db in auth_db product_db order_db inventory_db payment_db; do
  [[ -s "$BACKUP_DIR_ARG/$db.dump" ]] || { echo "Missing or empty backup: $db.dump" >&2; exit 4; }
done
docker compose --env-file "$ENV_FILE" -f docker-compose.deploy.yml stop api-gateway auth-service product-service order-service inventory-service payment-service
for db in auth_db product_db order_db inventory_db payment_db; do
  echo "Replacing $db from backup"
  docker compose --env-file "$ENV_FILE" -f docker-compose.deploy.yml exec -T postgres \
    sh -c 'dropdb --if-exists -U "$POSTGRES_USER" "$1" && createdb -U "$POSTGRES_USER" "$1"' sh "$db"
  docker compose --env-file "$ENV_FILE" -f docker-compose.deploy.yml exec -T postgres \
    sh -c 'pg_restore --clean --if-exists --no-owner -U "$POSTGRES_USER" -d "$1"' sh "$db" < "$BACKUP_DIR_ARG/$db.dump"
done
echo "Restore finished. Start services and perform the documented smoke tests."

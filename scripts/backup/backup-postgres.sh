#!/usr/bin/env bash
set -euo pipefail
umask 077
ROOT_DIR="$(cd "$(dirname "${BASH_SOURCE[0]}")/../.." && pwd)"
cd "$ROOT_DIR"
ENV_FILE="${COMMERCEFLOW_ENV_FILE:-.env.deploy}"
[[ -f "$ENV_FILE" ]] || { echo "Missing $ENV_FILE" >&2; exit 1; }
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
OUT_DIR="${BACKUP_DIR:-$ROOT_DIR/backups}/$STAMP"
mkdir -p "$OUT_DIR"
chmod 700 "$OUT_DIR"
for db in auth_db product_db order_db inventory_db payment_db; do
  echo "Backing up $db"
  docker compose --env-file "$ENV_FILE" -f docker-compose.deploy.yml exec -T postgres \
    sh -c 'pg_dump -Fc -U "$POSTGRES_USER" "$1"' sh "$db" > "$OUT_DIR/$db.dump"
done
(
  cd "$(dirname "$OUT_DIR")"
  tar -czf "$STAMP.tar.gz" "$STAMP"
)
(cd "$OUT_DIR" && sha256sum *.dump > SHA256SUMS)
echo "Backup written to $OUT_DIR and $(dirname "$OUT_DIR")/$STAMP.tar.gz"

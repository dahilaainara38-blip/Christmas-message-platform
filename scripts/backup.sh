#!/bin/sh
set -eu

ROOT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
ENV_FILE=${ENV_FILE:-"$ROOT_DIR/.env.prod"}
COMPOSE_FILE="$ROOT_DIR/compose.prod.yaml"
BACKUP_ROOT=${BACKUP_ROOT:-"$ROOT_DIR/backups"}
STAMP=$(date -u +"%Y%m%dT%H%M%SZ")
TARGET="$BACKUP_ROOT/$STAMP"

if [ ! -f "$ENV_FILE" ]; then
  printf 'Missing production env file: %s\n' "$ENV_FILE" >&2
  exit 1
fi

mkdir -p "$TARGET"

compose() {
  docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@"
}

printf 'Backing up MySQL...\n'
compose exec -T mysql sh -lc \
  'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysqldump -u"$MYSQL_USER" --single-transaction --quick --routines --triggers --no-tablespaces "$MYSQL_DATABASE"' \
  | gzip -9 > "$TARGET/mysql.sql.gz"

printf 'Backing up share assets...\n'
compose exec -T backend tar -C /app/data/share-assets -czf - . \
  > "$TARGET/share-assets.tar.gz"

(
  cd "$TARGET"
  if command -v sha256sum >/dev/null 2>&1; then
    sha256sum mysql.sql.gz share-assets.tar.gz > SHA256SUMS
  else
    shasum -a 256 mysql.sql.gz share-assets.tar.gz > SHA256SUMS
  fi
)

printf 'Backup complete: %s\n' "$TARGET"

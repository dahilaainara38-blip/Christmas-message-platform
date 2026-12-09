#!/bin/sh
set -eu

ROOT_DIR=$(CDPATH= cd -- "$(dirname -- "$0")/.." && pwd)
ENV_FILE=${ENV_FILE:-"$ROOT_DIR/.env.prod"}
COMPOSE_FILE="$ROOT_DIR/compose.prod.yaml"
TARGET=${1:-}

if [ -z "$TARGET" ] || [ ! -d "$TARGET" ]; then
  printf 'Usage: %s <backup-directory>\n' "$0" >&2
  exit 1
fi
if [ ! -f "$ENV_FILE" ]; then
  printf 'Missing production env file: %s\n' "$ENV_FILE" >&2
  exit 1
fi
for file in mysql.sql.gz share-assets.tar.gz; do
  if [ ! -f "$TARGET/$file" ]; then
    printf 'Missing backup file: %s\n' "$TARGET/$file" >&2
    exit 1
  fi
done

if [ "${FORCE:-0}" != "1" ]; then
  printf 'This overwrites the production database. Type RESTORE to continue: '
  read -r answer
  if [ "$answer" != "RESTORE" ]; then
    printf 'Restore cancelled.\n'
    exit 1
  fi
fi

compose() {
  docker compose --env-file "$ENV_FILE" -f "$COMPOSE_FILE" "$@"
}

printf 'Stopping application containers...\n'
compose stop frontend backend

printf 'Restoring MySQL...\n'
gzip -dc "$TARGET/mysql.sql.gz" \
  | compose exec -T mysql sh -lc \
    'export MYSQL_PWD="$MYSQL_PASSWORD"; exec mysql -u"$MYSQL_USER" "$MYSQL_DATABASE"'

printf 'Restoring share assets...\n'
compose run --rm --no-deps -T --entrypoint sh backend \
  -c 'tar -C /app/data/share-assets -xzf -' \
  < "$TARGET/share-assets.tar.gz"

printf 'Starting application containers...\n'
compose up -d backend frontend

printf 'Restore submitted. Check container health before reopening traffic.\n'

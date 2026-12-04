#!/usr/bin/env sh
# Usage:  scripts/seed.sh            load demo data
#         scripts/seed.sh remove     remove it again
# Requires the stack's database to be running:  docker compose up -d db   (and the backend started once, so Flyway ran)
set -eu
cd "$(dirname "$0")/.."
[ -f .env ] && . ./.env
DB_USER="${POSTGRES_USER:-foodrescue}"; DB_NAME="${POSTGRES_DB:-foodrescue}"
FILE=db/seed/dev_seed.sql
[ "${1:-}" = "remove" ] && FILE=db/seed/dev_unseed.sql
docker compose exec -T db psql -v ON_ERROR_STOP=1 -U "$DB_USER" -d "$DB_NAME" < "$FILE"

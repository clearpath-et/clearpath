#!/usr/bin/env bash
# Export ClearPath's Neon Postgres database to a timestamped SQL file.
# Dumps stay in db/backups/ and are gitignored.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
BACKUP_DIR="$ROOT/db/backups"
ENV_FILE="$ROOT/clearpath-api/.env"
KEEP_DAYS="${CLEARPATH_BACKUP_KEEP_DAYS:-14}"

read_db_url() {
  if [[ -n "${CLEARPATH_DB_URL:-}" ]]; then
    printf '%s' "$CLEARPATH_DB_URL"
    return
  fi
  if [[ ! -f "$ENV_FILE" ]]; then
    echo "Set CLEARPATH_DB_URL or create clearpath-api/.env from .env.example." >&2
    exit 1
  fi
  local line
  line="$(grep -E '^[[:space:]]*CLEARPATH_DB_URL=' "$ENV_FILE" | tail -n 1 || true)"
  if [[ -z "$line" ]]; then
    echo "clearpath-api/.env has no CLEARPATH_DB_URL." >&2
    exit 1
  fi
  local value="${line#*=}"
  value="${value%$'\r'}"
  value="${value#\"}"
  value="${value%\"}"
  value="${value#\'}"
  value="${value%\'}"
  printf '%s' "$value"
}

# Neon pooled hosts cannot run pg_dump. Use the direct host when the URL is pooled.
direct_url() {
  local url="$1"
  printf '%s' "${url/-pooler./.}"
}

dump_with_pg_dump() {
  local url="$1"
  local out="$2"
  pg_dump --no-owner --no-acl --clean --if-exists --format=plain --file="$out" "$url"
}

dump_with_docker() {
  local url="$1"
  local out="$2"
  docker run --rm postgres:18 \
    pg_dump --no-owner --no-acl --clean --if-exists --format=plain "$url" >"$out"
}

URL="$(direct_url "$(read_db_url)")"
if [[ -z "$URL" ]]; then
  echo "CLEARPATH_DB_URL is empty." >&2
  exit 1
fi

mkdir -p "$BACKUP_DIR"
STAMP="$(date +%Y%m%d-%H%M%S)"
OUT="$BACKUP_DIR/clearpath-$STAMP.sql"
TMP="$OUT.tmp"

if command -v pg_dump >/dev/null 2>&1; then
  dump_with_pg_dump "$URL" "$TMP"
elif command -v docker >/dev/null 2>&1; then
  dump_with_docker "$URL" "$TMP"
else
  echo "Install PostgreSQL client tools (pg_dump) or Docker, then run this script again." >&2
  exit 1
fi

if [[ ! -s "$TMP" ]]; then
  rm -f "$TMP"
  echo "The dump file was empty. Check the database URL and try again." >&2
  exit 1
fi

mv "$TMP" "$OUT"
find "$BACKUP_DIR" -name 'clearpath-*.sql' -mtime +"$KEEP_DAYS" -delete

echo "Wrote $OUT"
echo "Restore with: bash scripts/restore-db.sh --yes \"$OUT\""

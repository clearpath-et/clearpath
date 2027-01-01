#!/usr/bin/env bash
# Restore a ClearPath SQL dump. This replaces the current tables.
set -euo pipefail

ROOT="$(cd "$(dirname "$0")/.." && pwd)"
ENV_FILE="$ROOT/clearpath-api/.env"

usage() {
  echo "Usage: bash scripts/restore-db.sh --yes db/backups/clearpath-YYYYMMDD-HHMMSS.sql" >&2
  exit 1
}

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

direct_url() {
  local url="$1"
  printf '%s' "${url/-pooler./.}"
}

YES=0
FILE=""
for arg in "$@"; do
  case "$arg" in
    --yes) YES=1 ;;
    -h|--help) usage ;;
    *) FILE="$arg" ;;
  esac
done

if [[ "$YES" -ne 1 || -z "$FILE" ]]; then
  usage
fi
if [[ ! -f "$FILE" ]]; then
  echo "Dump file not found: $FILE" >&2
  exit 1
fi

URL="$(direct_url "$(read_db_url)")"

if command -v psql >/dev/null 2>&1; then
  psql "$URL" -v ON_ERROR_STOP=1 -f "$FILE"
elif command -v docker >/dev/null 2>&1; then
  docker run --rm -i postgres:18 \
    psql "$URL" -v ON_ERROR_STOP=1 <"$FILE"
else
  echo "Install PostgreSQL client tools (psql) or Docker, then run this script again." >&2
  exit 1
fi

echo "Restored $FILE"

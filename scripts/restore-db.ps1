# Restore a ClearPath SQL dump. This replaces the current tables.
param(
  [switch]$Yes,
  [Parameter(Mandatory = $false)]
  [string]$Dump
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
$EnvFile = Join-Path $Root "clearpath-api\.env"

if (-not $Yes -or -not $Dump) {
  Write-Error "Usage: powershell -File scripts/restore-db.ps1 -Yes -Dump db/backups/clearpath-YYYYMMDD-HHMMSS.sql"
}

if (-not (Test-Path $Dump)) {
  throw "Dump file not found: $Dump"
}

function Get-ClearPathDbUrl {
  if ($env:CLEARPATH_DB_URL) { return $env:CLEARPATH_DB_URL }
  if (-not (Test-Path $EnvFile)) {
    throw "Set CLEARPATH_DB_URL or create clearpath-api/.env from .env.example."
  }
  $line = Get-Content $EnvFile | Where-Object { $_ -match '^\s*CLEARPATH_DB_URL=' } | Select-Object -Last 1
  if (-not $line) { throw "clearpath-api/.env has no CLEARPATH_DB_URL." }
  $value = ($line -split '=', 2)[1].Trim()
  if ($value.StartsWith('"') -and $value.EndsWith('"')) { $value = $value.Substring(1, $value.Length - 2) }
  if ($value.StartsWith("'") -and $value.EndsWith("'")) { $value = $value.Substring(1, $value.Length - 2) }
  return $value
}

$Url = (Get-ClearPathDbUrl).Replace("-pooler.", ".")
$psql = Get-Command psql -ErrorAction SilentlyContinue
$docker = Get-Command docker -ErrorAction SilentlyContinue

if ($psql) {
  Get-Content -Raw $Dump | psql $Url -v ON_ERROR_STOP=1
  if ($LASTEXITCODE -ne 0) { throw "psql restore failed." }
} elseif ($docker) {
  Get-Content -Raw $Dump | docker run --rm -i postgres:18 psql $Url -v ON_ERROR_STOP=1
  if ($LASTEXITCODE -ne 0) { throw "Docker psql restore failed." }
} else {
  throw "Install PostgreSQL client tools (psql) or Docker, then run this script again."
}

Write-Output "Restored $Dump"

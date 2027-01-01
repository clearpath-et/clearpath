# Export ClearPath's Neon Postgres database to a timestamped SQL file.
# Dumps stay in db/backups/ and are gitignored.
$ErrorActionPreference = "Stop"

$Root = Split-Path -Parent $PSScriptRoot
$BackupDir = Join-Path $Root "db\backups"
$EnvFile = Join-Path $Root "clearpath-api\.env"
$KeepDays = if ($env:CLEARPATH_BACKUP_KEEP_DAYS) { [int]$env:CLEARPATH_BACKUP_KEEP_DAYS } else { 14 }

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

function Get-DirectUrl([string]$Url) {
  return $Url.Replace("-pooler.", ".")
}

$Url = Get-DirectUrl (Get-ClearPathDbUrl)
if (-not $Url) { throw "CLEARPATH_DB_URL is empty." }

New-Item -ItemType Directory -Force -Path $BackupDir | Out-Null
$Stamp = Get-Date -Format "yyyyMMdd-HHmmss"
$Out = Join-Path $BackupDir "clearpath-$Stamp.sql"
$Tmp = "$Out.tmp"

$pgDump = Get-Command pg_dump -ErrorAction SilentlyContinue
$docker = Get-Command docker -ErrorAction SilentlyContinue

if ($pgDump) {
  & pg_dump --no-owner --no-acl --clean --if-exists --format=plain --file=$Tmp $Url
  if ($LASTEXITCODE -ne 0) { throw "pg_dump failed." }
} elseif ($docker) {
  $dumpText = docker run --rm postgres:18 pg_dump --no-owner --no-acl --clean --if-exists --format=plain $Url
  if ($LASTEXITCODE -ne 0) { throw "Docker pg_dump failed." }
  [System.IO.File]::WriteAllText($Tmp, ($dumpText -join "`n"))
  if ($LASTEXITCODE -ne 0) { throw "Docker pg_dump failed." }
} else {
  throw "Install PostgreSQL client tools (pg_dump) or Docker, then run this script again."
}

if (-not (Test-Path $Tmp) -or (Get-Item $Tmp).Length -eq 0) {
  Remove-Item $Tmp -ErrorAction SilentlyContinue
  throw "The dump file was empty. Check the database URL and try again."
}

Move-Item -Force $Tmp $Out
Get-ChildItem $BackupDir -Filter "clearpath-*.sql" |
  Where-Object { $_.LastWriteTime -lt (Get-Date).AddDays(-$KeepDays) } |
  Remove-Item -Force

Write-Output "Wrote $Out"
Write-Output "Restore with: powershell -File scripts/restore-db.ps1 -Yes -Dump `"$Out`""

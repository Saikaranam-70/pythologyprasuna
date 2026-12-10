Param(
    [switch]$StartInfraOnly
)

$ErrorActionPreference = "Stop"
$RepoRoot = Split-Path -Parent $PSScriptRoot

Write-Host "Starting local integration stack for Knowledge of Quantum Medicine (JSS)..." -ForegroundColor Cyan

if (Get-Command docker -ErrorAction SilentlyContinue) {
    docker compose -f "$RepoRoot\infrastructure\docker-compose.dev.yml" up -d
    Write-Host "MongoDB (27017), Redis (6379), MinIO (9000/9001), MailHog (1025/8025) running." -ForegroundColor Green
} else {
    Write-Warning "Docker CLI not found; ensure local MongoDB, Redis, and MinIO instances are running."
}

$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (Test-Path $adb) {
    $devices = & $adb devices
    if ($devices -match "\sdevice$") {
        & $adb reverse tcp:8080 tcp:8080 | Out-Null
        Write-Host "Configured adb reverse tcp:8080 tcp:8080 for connected Android device." -ForegroundColor Green
    }
}

if ($StartInfraOnly) {
    exit 0
}

Write-Host ""
Write-Host "Next terminal commands:" -ForegroundColor Yellow
Write-Host "  1. Backend : cd backend ; mvn spring-boot:run"
Write-Host "  2. Website : cd apps/website ; npm run dev"
Write-Host "  3. Admin   : cd apps/admin ; npm run dev -- -p 3001"

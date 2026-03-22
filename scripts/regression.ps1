# Regression: tagged @Tag("regression") unit tests + integration tests (requires Docker for Testcontainers).
$ErrorActionPreference = "Stop"
$root = Split-Path -Parent $PSScriptRoot
$svc = Join-Path $root "lseg-publisher-service"
Set-Location $svc
$mvnw = Join-Path $svc "mvnw.cmd"
if (-not (Test-Path $mvnw)) {
    Write-Error "Maven Wrapper not found at $mvnw"
}
& $mvnw -q -Pregression test
& $mvnw -q verify

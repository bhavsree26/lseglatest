<#
.SYNOPSIS
  Start local Docker dependencies and print commands to run the API + Angular.

.PARAMETER Mode
  minimal  = Postgres + WireMock EMA only (use Spring profile local-docker-nosolace)
  solace   = minimal + Solace broker (use profile local-docker; queue must exist on broker)
  full     = minimal + Solace + Prometheus + Grafana
#>
param(
    [ValidateSet("minimal", "solace", "full")]
    [string] $Mode = "minimal",
    [switch] $SkipDocker,
    [switch] $RunApi
)

$ErrorActionPreference = "Stop"
$Root = Split-Path -Parent $PSScriptRoot
Set-Location $Root

function Wait-TcpPort {
    param([string] $Address = "127.0.0.1", [int] $Port, [int] $TimeoutSec = 60)
    $deadline = (Get-Date).AddSeconds($TimeoutSec)
    while ((Get-Date) -lt $deadline) {
        try {
            $c = [System.Net.Sockets.TcpClient]::new()
            $c.Connect($Address, $Port)
            $c.Close()
            return
        } catch {
            Start-Sleep -Seconds 1
        }
    }
    throw "Timeout waiting for ${Address}:$Port"
}

if (-not $SkipDocker) {
    if (-not (Get-Command docker -ErrorAction SilentlyContinue)) {
        Write-Error "Docker is not installed or not on PATH."
    }
    $services = @("postgres", "ema-proxy")
    if ($Mode -eq "solace" -or $Mode -eq "full") { $services += "solace" }
    if ($Mode -eq "full") { $services += @("prometheus", "grafana") }
    Write-Host "Starting: $($services -join ', ')" -ForegroundColor Cyan
    docker compose up -d $services
    Wait-TcpPort -Port 5432
    Wait-TcpPort -Port 18089
    if ($Mode -eq "solace" -or $Mode -eq "full") {
        Write-Host "Waiting for Solace SMF (55555)..." -ForegroundColor DarkGray
        Wait-TcpPort -Port 55555 -TimeoutSec 120
    }
}

Write-Host ""
Write-Host "=== Local test (pick one) ===" -ForegroundColor Green
Write-Host "1) API + Postgres + WireMock EMA (no Solace):"
Write-Host "   cd lseg-publisher-service"
Write-Host "   .\mvnw.cmd spring-boot:run `"-Dspring-boot.run.profiles=local-docker-nosolace`""
Write-Host ""
Write-Host "2) API + Postgres + WireMock + Solace (create queue basket/prices/v1 first):"
Write-Host "   `$env:SOLACE_JMS_CLIENT_USERNAME='default'; `$env:SOLACE_JMS_CLIENT_PASSWORD='default'"
Write-Host "   .\mvnw.cmd spring-boot:run `"-Dspring-boot.run.profiles=local-docker,solace-basic`""
Write-Host ""
Write-Host "3) Kerberos to Solace (after krb5 + JAAS + ticket):"
Write-Host "   `$env:JAVA_TOOL_OPTIONS='-Djava.security.krb5.conf=... -Djava.security.auth.login.config=...'"
Write-Host "   .\mvnw.cmd spring-boot:run `"-Dspring-boot.run.profiles=local-docker,solace-kerberos`""
Write-Host ""
Write-Host "4) Angular UI (separate terminal):"
Write-Host "   cd lseg-publisher-ui && npm start"
Write-Host ""
Write-Host "5) Send sample REST publish:"
Write-Host "   pwsh scripts/load-prices.ps1 -Baskets 5"
Write-Host ""

if ($RunApi) {
    $profile = if ($Mode -eq "minimal") { "local-docker-nosolace" } else { "local-docker,solace-basic" }
    Set-Location (Join-Path $Root "lseg-publisher-service")
    & .\mvnw.cmd spring-boot:run "-Dspring-boot.run.profiles=$profile"
}

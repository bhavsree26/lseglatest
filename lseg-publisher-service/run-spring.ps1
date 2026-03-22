# Run Spring Boot via Maven Wrapper without PowerShell breaking -Dspring-boot.run.profiles=… on dots.
param(
    [Parameter(Position = 0)]
    [string] $Profiles = "local"
)
$ErrorActionPreference = "Stop"
$mvnw = Join-Path $PSScriptRoot "mvnw.cmd"
if (-not (Test-Path $mvnw)) {
    throw "mvnw.cmd not found: $mvnw"
}
& $mvnw @("spring-boot:run", "-Dspring-boot.run.profiles=$Profiles")

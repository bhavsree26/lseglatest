# Fire synthetic basket updates at the REST ingress (same ordering rules as Solace).
# Uses Invoke-WebRequest (Windows PowerShell 5.1 and PowerShell 7+).
param(
    [int] $Baskets = 2000,
    [string] $BaseUrl = "http://localhost:8080",
    [switch] $Continuous,
    [int] $IntervalMs = 500,
    [int] $RotateBaskets = 4,
    # Appended to basket names in -Continuous mode (default "test" matches application-local non-prod suffix filter).
    [string] $BasketNameSuffix = "test"
)
$ErrorActionPreference = "Stop"

function Send-OnePublish {
    param([string] $Name, [double] $Bid, [double] $Ask, [double] $Last)
    $t = [DateTimeOffset]::UtcNow.ToString("o")
    $json = "{`"basketName`":`"$Name`",`"bidPrice`":$Bid,`"askPrice`":$Ask,`"lastPrice`":$Last,`"currency`":`"USD`",`"publishTime`":`"$t`"}"
    # Spring returns 202 Accepted with no body; Invoke-WebRequest handles that (Invoke-RestMethod may error on 5.1).
    $null = Invoke-WebRequest -Method Post -Uri "$BaseUrl/api/v1/prices/publish" -ContentType "application/json; charset=utf-8" -Body $json -UseBasicParsing
}

if ($Continuous) {
    Write-Host "Continuous pump: BaseUrl=$BaseUrl intervalMs=$IntervalMs suffix='$BasketNameSuffix' rotating $($RotateBaskets) baskets (Ctrl+C to stop)"
    $seq = 0
    while ($true) {
        $seq++
        $idx = (($seq - 1) % $RotateBaskets) + 1
        $name = "PUMP-$idx$BasketNameSuffix"
        $base = 100 + ($seq % 50)
        Send-OnePublish -Name $name -Bid $base -Ask ($base + 1) -Last ($base + 0.5)
        Start-Sleep -Milliseconds $IntervalMs
    }
}

for ($i = 1; $i -le $Baskets; $i++) {
    $name = "LOAD-$i"
    Send-OnePublish -Name $name -Bid $i -Ask ($i + 1) -Last ($i + 0.5)
}
Write-Host "Enqueued $Baskets publish requests."

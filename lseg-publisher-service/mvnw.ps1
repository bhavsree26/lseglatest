# PowerShell splits unquoted -D system properties on dots (e.g. -Dspring-boot + .run.profiles=local, or
# -Dexpression=project + .version). Rejoin any -D… token with following arguments that start with '.' before mvnw.cmd.
$ErrorActionPreference = "Stop"
$mvnwCmd = Join-Path $PSScriptRoot "mvnw.cmd"
if (-not (Test-Path $mvnwCmd)) {
    throw "mvnw.cmd not found: $mvnwCmd"
}
$raw = @($args)
$out = [System.Collections.ArrayList]@()
$i = 0
while ($i -lt $raw.Count) {
    $t = [string]$raw[$i]
    if ($t.StartsWith('-D') -and $t.Length -gt 2) {
        $merged = $t
        $i++
        while ($i -lt $raw.Count) {
            $n = [string]$raw[$i]
            if ($n.StartsWith('.')) {
                $merged += $n
                $i++
            } else {
                break
            }
        }
        [void]$out.Add($merged)
    } else {
        [void]$out.Add($t)
        $i++
    }
}
& $mvnwCmd @($out.ToArray())
exit $LASTEXITCODE

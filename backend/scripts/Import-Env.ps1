param([string]$Path = (Join-Path $PSScriptRoot '..\.env'))

$ErrorActionPreference = 'Stop'
if (-not (Test-Path -LiteralPath $Path -PathType Leaf)) { throw 'Environment file not found. Copy .env.example to .env and configure local values first.' }
$lineNumber = 0
foreach ($line in Get-Content -LiteralPath $Path) {
    $lineNumber++
    if ([string]::IsNullOrWhiteSpace($line) -or $line.TrimStart().StartsWith('#')) { continue }
    $parts = $line.Split('=', 2)
    if ($parts.Count -ne 2 -or $parts[0] -notmatch '^[A-Z_][A-Z0-9_]*$') {
        throw "Invalid environment entry at line $lineNumber. Use NAME=value without quotes or export."
    }
    # Literal values: no evaluation, expansion, or printing of secrets.
    [Environment]::SetEnvironmentVariable($parts[0], $parts[1], 'Process')
}
Write-Output 'Environment variables loaded into the current PowerShell process.'

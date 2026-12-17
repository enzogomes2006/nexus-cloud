param([string]$PostgresBin = $env:PG_BIN)

$ErrorActionPreference = 'Stop'
if (-not $PostgresBin) {
    $PostgresBin = Join-Path $env:LOCALAPPDATA 'Programs\PostgreSQL\17\pgsql\bin'
}
$databaseRoot = Join-Path $env:LOCALAPPDATA 'NexusCloud\postgresql'
$cluster = Join-Path $databaseRoot 'data'
$pgCtl = Join-Path $PostgresBin 'pg_ctl.exe'
if (-not (Test-Path -LiteralPath (Join-Path $cluster 'PG_VERSION'))) {
    throw 'Nexus Cloud cluster is not provisioned. See docs/database/setup.md.'
}
& $pgCtl -D $cluster status | Out-Null
if ($LASTEXITCODE -eq 0) { Write-Output 'Nexus Cloud PostgreSQL is already running.'; return }
if (Get-NetTCPConnection -LocalPort 5433 -State Listen -ErrorAction SilentlyContinue) {
    throw 'Port 5433 belongs to another process. No process was stopped.'
}
$control = Start-Process -FilePath $pgCtl -ArgumentList @('-D', ('"' + $cluster + '"'), '-l', ('"' + (Join-Path $databaseRoot 'server.log') + '"'), '-w', 'start') -PassThru -WindowStyle Hidden -RedirectStandardOutput (Join-Path $databaseRoot 'start.log') -RedirectStandardError (Join-Path $databaseRoot 'start-error.log')
if (-not $control.WaitForExit(30000) -or $control.ExitCode -ne 0) {
    throw 'PostgreSQL startup failed; inspect the local start logs.'
}
Write-Output 'Nexus Cloud PostgreSQL started on its configured loopback port 5433.'

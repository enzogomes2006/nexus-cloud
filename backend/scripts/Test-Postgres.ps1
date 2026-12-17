param(
    [string]$PostgresBin = $env:PG_BIN,
    [switch]$SmokeTest
)

$ErrorActionPreference = 'Stop'
if (-not $PostgresBin) {
    $PostgresBin = Join-Path $env:LOCALAPPDATA 'Programs\PostgreSQL\17\pgsql\bin'
}
foreach ($binary in @('initdb.exe', 'pg_ctl.exe', 'createdb.exe', 'psql.exe')) {
    if (-not (Test-Path -LiteralPath (Join-Path $PostgresBin $binary))) {
        throw "Missing $binary. Supply -PostgresBin with your PostgreSQL bin directory."
    }
}
$backend = Split-Path $PSScriptRoot -Parent
$temporaryRoot = Join-Path ([IO.Path]::GetTempPath()) ('nexus-cloud-tests-' + [guid]::NewGuid().ToString('N'))
$cluster = Join-Path $temporaryRoot 'data'
$null = New-Item -ItemType Directory -Path $temporaryRoot
$listener = [Net.Sockets.TcpListener]::new([Net.IPAddress]::Loopback, 0)
$listener.Start()
$databasePort = $listener.LocalEndpoint.Port
$listener.Stop()
$savedEnvironment = @{}
$environmentNames = @('TEST_DB_URL', 'TEST_DB_USERNAME', 'TEST_DB_PASSWORD', 'DB_URL', 'DB_USERNAME', 'DB_PASSWORD', 'SPRING_PROFILES_ACTIVE', 'PGPASSWORD')
foreach ($name in $environmentNames) { $savedEnvironment[$name] = [Environment]::GetEnvironmentVariable($name, 'Process') }
$databaseStarted = $false
$app = $null
try {
    # Use password authentication even in the isolated local test cluster.
    $identity = [Security.Principal.WindowsIdentity]::GetCurrent().Name
    & icacls.exe $temporaryRoot /inheritance:r /grant:r "${identity}:(OI)(CI)F" 'SYSTEM:(OI)(CI)F' | Out-Null
    if ($LASTEXITCODE -ne 0) { throw 'Could not restrict test directory access' }
    $testPassword = [Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
    $passwordFile = Join-Path $temporaryRoot 'password.txt'
    [IO.File]::WriteAllText($passwordFile, $testPassword, [Text.UTF8Encoding]::new($false))
    $env:PGPASSWORD = $testPassword
    & (Join-Path $PostgresBin 'initdb.exe') -D $cluster -U nexus_test -A scram-sha-256 --encoding=UTF8 --locale=C --pwfile=$passwordFile
    if ($LASTEXITCODE -ne 0) { throw 'Could not initialize isolated PostgreSQL' }
    @"
listen_addresses = '127.0.0.1'
port = $databasePort
log_error_verbosity = terse
log_min_error_statement = panic
"@ | Add-Content -LiteralPath (Join-Path $cluster 'postgresql.conf')
    # Isolate inherited Windows handles: invoking pg_ctl through a captured pipeline
    # can keep that pipeline open for the lifetime of the postgres child process.
    $control = Start-Process -FilePath (Join-Path $PostgresBin 'pg_ctl.exe') -ArgumentList @('-D', ('"' + $cluster + '"'), '-l', ('"' + (Join-Path $temporaryRoot 'postgres.log') + '"'), '-w', 'start') -PassThru -WindowStyle Hidden -RedirectStandardOutput (Join-Path $temporaryRoot 'pg-start.log') -RedirectStandardError (Join-Path $temporaryRoot 'pg-start-error.log')
    if (-not $control.WaitForExit(30000) -or $control.ExitCode -ne 0) { throw 'Could not start isolated PostgreSQL; inspect pg-start logs' }
    $databaseStarted = $true
    & (Join-Path $PostgresBin 'createdb.exe') -h 127.0.0.1 -p $databasePort -U nexus_test nexus_cloud_test
    if ($LASTEXITCODE -ne 0) { throw 'Could not create isolated test database' }
    & (Join-Path $PostgresBin 'psql.exe') -X -w -h 127.0.0.1 -p $databasePort -U nexus_test -d nexus_cloud_test -c 'SHOW server_version; SHOW port;'
    if ($LASTEXITCODE -ne 0) { throw 'Could not query isolated server' }
    $env:TEST_DB_URL = "jdbc:postgresql://127.0.0.1:$databasePort/nexus_cloud_test"
    $env:TEST_DB_USERNAME = 'nexus_test'
    $env:TEST_DB_PASSWORD = $testPassword
    $env:SPRING_PROFILES_ACTIVE = 'test'
    Push-Location $backend
    try {
        & .\mvnw.cmd --batch-mode clean verify
        if ($LASTEXITCODE -ne 0) { throw 'Maven verification failed; inspect test reports' }
    } finally { Pop-Location }

    if ($SmokeTest) {
        & (Join-Path $PostgresBin 'createdb.exe') -h 127.0.0.1 -p $databasePort -U nexus_test nexus_cloud_smoke
        if ($LASTEXITCODE -ne 0) { throw 'Could not create isolated smoke database' }
        $env:DB_URL = "jdbc:postgresql://127.0.0.1:$databasePort/nexus_cloud_smoke"
        $env:DB_USERNAME = 'nexus_test'
        $env:DB_PASSWORD = $testPassword
        $env:SPRING_PROFILES_ACTIVE = 'dev'
        $java = (Get-Command java -ErrorAction Stop).Source
        $jar = Get-ChildItem -LiteralPath (Join-Path $backend 'target') -Filter '*.jar' | Select-Object -First 1
        if (-not $jar) { throw 'Built application jar not found' }
        # Start twice against the same NEW database to verify migration reuse.
        foreach ($attempt in 1..2) {
            $stdout = Join-Path $temporaryRoot "application-$attempt.log"
            $stderr = Join-Path $temporaryRoot "application-$attempt-error.log"
            $app = Start-Process -FilePath $java -ArgumentList @('-jar', ('"' + $jar.FullName + '"'), '--server.address=127.0.0.1', '--server.port=0') -PassThru -WindowStyle Hidden -RedirectStandardOutput $stdout -RedirectStandardError $stderr
            $deadline = [DateTime]::UtcNow.AddSeconds(60)
            $httpPort = $null
            do {
                if ($app.HasExited) { throw "Application exited; inspect $stdout and $stderr" }
                $log = Get-Content -LiteralPath $stdout -Raw -ErrorAction SilentlyContinue
                if ($log -match 'Tomcat started on port (\d+)') { $httpPort = $Matches[1] }
                if (-not $httpPort) { Start-Sleep -Milliseconds 500 }
            } while (-not $httpPort -and [DateTime]::UtcNow -lt $deadline)
            if (-not $httpPort) { throw 'Application startup timed out' }
            $response = Invoke-RestMethod -Uri "http://127.0.0.1:$httpPort/api/health"
            if ($response.status -ne 'UP' -or $response.application -ne 'Nexus Cloud' -or $response.version -ne '0.0.1-SNAPSHOT') {
                throw 'Health contract did not match'
            }
            Write-Output "Smoke startup $attempt successful: GET /api/health returned the expected JSON."
            Stop-Process -Id $app.Id
            $app.WaitForExit()
            $app = $null
        }
        & (Join-Path $PostgresBin 'psql.exe') -X -w -h 127.0.0.1 -p $databasePort -U nexus_test -d nexus_cloud_smoke -c 'SELECT version, description, success FROM flyway_schema_history WHERE version IS NOT NULL ORDER BY installed_rank; SELECT code FROM roles ORDER BY code; SELECT count(*) AS accounts FROM accounts;'
        if ($LASTEXITCODE -ne 0) { throw 'Migration verification query failed' }
    }
} finally {
    if ($app -and -not $app.HasExited) { Stop-Process -Id $app.Id; $app.WaitForExit() }
    if ($databaseStarted) {
        & (Join-Path $PostgresBin 'pg_ctl.exe') -D $cluster -m fast -w stop
        if ($LASTEXITCODE -ne 0) { Write-Warning "Stop the test cluster manually with pg_ctl -D $cluster -m fast -w stop" }
    }
    foreach ($name in $environmentNames) { [Environment]::SetEnvironmentVariable($name, $savedEnvironment[$name], 'Process') }
    # Retain local evidence; never recursively delete database directories automatically.
    Write-Output "Isolated cluster and logs retained at: $temporaryRoot"
}

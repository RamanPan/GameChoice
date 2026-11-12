param(
    [string]$PythonExecutable = 'python',
    [string]$BrowserPath = ''
)
$ErrorActionPreference = 'Stop'
$projectPath = (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
Set-Location -LiteralPath $projectPath
if (-not $env:JAVA_HOME) { throw 'Set JAVA_HOME to a Java21 installation' }
if (-not $BrowserPath) {
    $BrowserPath = @(
        'C:/Program Files (x86)/Microsoft/Edge/Application/msedge.exe',
        'C:/Program Files/Microsoft/Edge/Application/msedge.exe',
        'C:/Program Files/Google/Chrome/Application/chrome.exe'
    ) | Where-Object { Test-Path -LiteralPath $_ } | Select-Object -First 1
}
if (-not $BrowserPath) { throw 'Set -BrowserPath to an installed Chromium browser' }
$jar = Join-Path $projectPath 'target/game-selector-0.0.1-SNAPSHOT.jar'
if (-not (Test-Path -LiteralPath $jar)) { throw 'Run mvnw.cmd -B verify first' }
$outputPath = Join-Path $projectPath 'target/qa'
New-Item -ItemType Directory -Path $outputPath -Force | Out-Null
$databaseName = 'qa_browser_' + [Guid]::NewGuid().ToString('N')
$databaseUser = (docker compose exec -T db printenv POSTGRES_USER).Trim()
if ($LASTEXITCODE -ne 0 -or -not $databaseUser) { throw 'Start docker compose up -d db first' }
$binding = (docker compose port db 5432).Trim()
if ($LASTEXITCODE -ne 0 -or $binding -notmatch ':(\d+)$') { throw 'PostgreSQL port is not published' }
$databasePort = $Matches[1]
$savedEnvironment = @{}
foreach ($name in @('DB_URL','DB_USERNAME','PYTHON_EXECUTABLE','JWT_SECRET','JWT_COOKIE_SECURE','JWT_COOKIE_DOMAIN')) {
    $savedEnvironment[$name] = [Environment]::GetEnvironmentVariable($name,'Process')
}
$env:DB_URL = 'jdbc:postgresql://localhost:' + $databasePort + '/' + $databaseName
$env:DB_USERNAME = $databaseUser
$env:PYTHON_EXECUTABLE = $PythonExecutable
$randomKey = New-Object byte[] 48
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($randomKey)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($randomKey)
$env:JWT_COOKIE_SECURE = 'false'
$env:JWT_COOKIE_DOMAIN = ''
$stdoutPath = Join-Path $outputPath 'browser-server.log'
$stderrPath = Join-Path $outputPath 'browser-server.err'
$browserProfile = Join-Path $outputPath ('edge-profile-' + [Guid]::NewGuid().ToString('N'))
$appProcess = $null
$edgeProcess = $null
$databaseCreated = $false
try {
    docker compose exec -T db createdb -U $databaseUser $databaseName
    if ($LASTEXITCODE -ne 0) { throw 'Cannot create isolated smoke database' }
    $databaseCreated = $true
    $appProcess = Start-Process -FilePath (Join-Path $env:JAVA_HOME 'bin/java.exe') -ArgumentList @('-jar',('"'+$jar+'"'),'--spring.profiles.active=local','--server.port=0') -WorkingDirectory $projectPath -WindowStyle Hidden -PassThru -RedirectStandardOutput $stdoutPath -RedirectStandardError $stderrPath
    $deadline = [DateTime]::UtcNow.AddSeconds(50)
    $port = $null
    while ([DateTime]::UtcNow -lt $deadline) {
        if ($appProcess.HasExited) { throw 'SSR application exited; see target/qa/browser-server logs' }
        $log = Get-Content -LiteralPath $stdoutPath -Raw -ErrorAction SilentlyContinue
        if ($log -match 'Started Application in' -and $log -match 'Tomcat started on port (\d+)') { $port=$Matches[1]; break }
        Start-Sleep -Milliseconds 250
    }
    if (-not $port) { throw 'Application startup timed out' }
    $edgeProcess = Start-Process -FilePath $BrowserPath -ArgumentList @('--headless=new','--disable-gpu','--no-first-run','--disable-extensions','--remote-debugging-port=0',('--user-data-dir="'+$browserProfile+'"'),'about:blank') -WindowStyle Hidden -PassThru -RedirectStandardOutput (Join-Path $outputPath 'browser.log') -RedirectStandardError (Join-Path $outputPath 'browser.err')
    $activePortFile = Join-Path $browserProfile 'DevToolsActivePort'
    $deadline = [DateTime]::UtcNow.AddSeconds(20)
    while (-not (Test-Path -LiteralPath $activePortFile) -and [DateTime]::UtcNow -lt $deadline) { Start-Sleep -Milliseconds 200 }
    if (-not (Test-Path -LiteralPath $activePortFile)) { throw 'Browser startup timed out' }
    $debugPort = (Get-Content -LiteralPath $activePortFile)[0]
    & $PythonExecutable scripts/qa/browser_smoke.py $port $debugPort $databaseName $databaseUser $stdoutPath $stderrPath
    if ($LASTEXITCODE -ne 0) { throw 'Browser smoke failed; see target/qa diagnostics' }
} finally {
    if ($edgeProcess -and -not $edgeProcess.HasExited) { Stop-Process -Id $edgeProcess.Id -ErrorAction SilentlyContinue }
    if ($appProcess -and -not $appProcess.HasExited) { Stop-Process -Id $appProcess.Id; $appProcess.WaitForExit() }
    if ($databaseCreated) {
        if ($databaseName -notmatch '^qa_browser_[0-9a-f]{32}$') { throw 'Unsafe temporary database name' }
        docker compose exec -T db dropdb -U $databaseUser --if-exists --force $databaseName
        if ($LASTEXITCODE -ne 0) { Write-Warning 'Temporary database cleanup failed' }
    }
    foreach ($name in $savedEnvironment.Keys) { [Environment]::SetEnvironmentVariable($name,$savedEnvironment[$name],'Process') }
}

param([string]$PythonExecutable = 'python', [switch]$KeepContainers)
# Windows PowerShell 5 treats native stderr progress as ErrorRecord when redirected.
# Native commands are gated by their exit codes below, not by stderr presence.
$ErrorActionPreference = 'Continue'
Set-Location -LiteralPath (Resolve-Path (Join-Path $PSScriptRoot '../..')).Path
New-Item -ItemType Directory -Force .tools/release | Out-Null
$names = @('POSTGRES_DB','POSTGRES_PORT','POSTGRES_PASSWORD','APP_PORT','JWT_SECRET','DEMO_ADMIN_EMAIL','DEMO_ADMIN_PASSWORD')
$saved = @{}
foreach ($name in $names) { $saved[$name] = [Environment]::GetEnvironmentVariable($name,'Process') }
$random = New-Object byte[] 48
$rng = [Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($random)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($random)
$env:POSTGRES_DB = 'release_acceptance'
$env:POSTGRES_PORT = '55439'
$env:APP_PORT = '18080'
$env:POSTGRES_PASSWORD = [Guid]::NewGuid().ToString('N')
$env:DEMO_ADMIN_EMAIL = 'release-admin@example.test'
$env:DEMO_ADMIN_PASSWORD = [Guid]::NewGuid().ToString('N')+'aA1!'
$project = 'gamechoice-release-' + [Guid]::NewGuid().ToString('N').Substring(0,8)
try {
    docker compose -p $project --profile app config --quiet
    if ($LASTEXITCODE -ne 0) { throw 'Compose config failed' }
    docker compose -p $project --profile app up -d --build --wait *> .tools/release/compose.log
    if ($LASTEXITCODE -ne 0) { throw 'Compose startup failed; see .tools/release/compose.log' }
    docker compose -p $project exec -T app java -version 2>&1 | Out-File .tools/release/runtime.log -Encoding utf8
    if ($LASTEXITCODE -ne 0) { throw 'Java runtime check failed' }
    docker compose -p $project exec -T app python3 --version | Out-File .tools/release/runtime.log -Encoding utf8 -Append
    if ($LASTEXITCODE -ne 0) { throw 'Python runtime check failed' }
    docker compose -p $project exec -T app id | Out-File .tools/release/runtime.log -Encoding utf8 -Append
    if ($LASTEXITCODE -ne 0) { throw 'Runtime user check failed' }
    & $PythonExecutable -u scripts/demo/verify_demo.py --url http://localhost:18080 --smoke
    if ($LASTEXITCODE -ne 0) { throw 'API/HTML release smoke failed' }
    $before = docker compose -p $project exec -T db psql -U game_selector -d release_acceptance -tAc 'SELECT count(*) FROM games WHERE is_demo;'
    if ($LASTEXITCODE -ne 0 -or $before.Trim() -ne '27') { throw 'Expected exactly 27 demo games' }
    docker compose -p $project stop app
    if ($LASTEXITCODE -ne 0) { throw 'SIGTERM stop failed' }
    docker compose -p $project --profile app up -d --wait
    if ($LASTEXITCODE -ne 0) { throw 'Restart failed' }
    $after = docker compose -p $project exec -T db psql -U game_selector -d release_acceptance -tAc 'SELECT count(*) FROM games WHERE is_demo;'
    if ($LASTEXITCODE -ne 0 -or $after.Trim() -ne '27') { throw 'Restart duplicated demo games' }
    docker compose -p $project logs --no-color app *> .tools/release/app.log
    $logs = Get-Content .tools/release/app.log -Raw
    if ($logs -notmatch 'Commencing graceful shutdown') { throw 'No graceful SIGTERM evidence' }
    if ($logs -notmatch 'SelectionCalculated' -or $logs -notmatch 'CatalogGameUpdated') { throw 'Missing committed operation events' }
    foreach ($secretValue in @($env:POSTGRES_PASSWORD,$env:JWT_SECRET,$env:DEMO_ADMIN_PASSWORD)) {
        if ($logs.Contains($secretValue)) { throw 'Secret leaked to server logs' }
    }
    Write-Output 'Fresh DB, demo migration/restart (27), SIGTERM, runtime and secret log checks: PASS'
} finally {
    if (-not $KeepContainers) {
        # Only this invocation's unique project and its disposable named volume.
        docker compose -p $project --profile app down -v
    }
    foreach ($name in $names) { [Environment]::SetEnvironmentVariable($name,$saved[$name],'Process') }
}

# Runs the stages of the CI/CD pipeline on this computer: build and test, deploy to Docker, Postman tests.
$ErrorActionPreference = 'Stop'
Set-Location (Join-Path $PSScriptRoot '..')

function Invoke-Stage([string]$Name, [scriptblock]$Command) {
    Write-Host "`n=== $Name ===" -ForegroundColor Cyan
    & $Command
    if ($LASTEXITCODE -ne 0) { throw "$Name failed" }
}

Invoke-Stage 'Build and test' { mvn -B -q -T 2 verify }
try {
    # short hold time, so that the expiry can be tested
    $env:RESERVATION_HOLD = '15s'
    $env:RESERVATION_EXPIRY_CHECK = '2s'
    Invoke-Stage 'Deploy to Docker' { docker compose up -d --build --wait --wait-timeout 240 }
    Invoke-Stage 'Postman tests' { npx --yes newman@6 run postman/smart-parking.postman_collection.json }
} finally {
    Remove-Item Env:RESERVATION_HOLD, Env:RESERVATION_EXPIRY_CHECK
}
Invoke-Stage 'Restore the normal 15 minute hold' { docker compose up -d --wait --wait-timeout 240 }
Write-Host "`nDeployed: http://localhost:8088" -ForegroundColor Green

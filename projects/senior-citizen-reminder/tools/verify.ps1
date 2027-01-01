# verify.ps1 — deterministic quality gate for the Nseet Android app.
# Runs the JVM unit tests AND assembles the debug APK in one Gradle invocation.
# Used by the workspace "maintenance-loop" skill; safe to run any time.
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1 -SkipTests
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1 -Lint
param(
    [switch]$SkipTests,
    [switch]$Lint
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$gradle = Join-Path $env:USERPROFILE "tools\gradle-8.9\bin\gradle.bat"
if (-not (Test-Path $gradle)) { $gradle = "gradle" }

Set-Location $projectRoot
$tasks = @()
if (-not $SkipTests) { $tasks += "testDebugUnitTest" }
$tasks += "assembleDebug"
if ($Lint) { $tasks += "lintDebug" }

Write-Host ("== verify: " + ($tasks -join " ") + " ==")
& $gradle -p android @tasks --no-daemon --console=plain
$code = $LASTEXITCODE
if ($code -ne 0) {
    Write-Host "VERIFY FAILED (gradle exit $code)"
    exit $code
}

$apk = Join-Path $projectRoot "android\app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apk) {
    $size = [math]::Round((Get-Item $apk).Length / 1KB, 0)
    Write-Host ("VERIFY OK - app-debug.apk ({0} KB)" -f $size)
} else {
    Write-Host "VERIFY OK (tests/build succeeded; APK not found at expected path)"
}

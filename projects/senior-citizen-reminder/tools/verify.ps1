# verify.ps1 — deterministic quality gate for the Nseet Android app.
# Regenerates strings from prototype/src/i18n.js (only rewritten if they changed),
# then runs the JVM unit tests AND assembles the debug APK in one Gradle invocation.
# Gradle runs with its daemon (kept warm between runs), build cache, parallel
# execution and the configuration cache (see android/gradle.properties).
# Used by the workspace "maintenance-loop" skill; safe to run any time.
#
# Usage:
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1 -SkipTests
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1 -Lint
#   powershell -ExecutionPolicy Bypass -File tools\verify.ps1 -Fast
#
# -Fast is for inner-loop builds only: it assembles the debug APK without running
# the unit tests (and without lint). Run the default gate, with all tests, before
# every commit.
param(
    [switch]$SkipTests,
    [switch]$Lint,
    [switch]$Fast
)

$ErrorActionPreference = "Stop"
$projectRoot = Split-Path -Parent $PSScriptRoot
$gradle = Join-Path $env:USERPROFILE "tools\gradle-8.9\bin\gradle.bat"
if (-not (Test-Path $gradle)) { $gradle = "gradle" }

Set-Location $projectRoot

Write-Host "== verify: strings =="
& node (Join-Path $PSScriptRoot "gen-android-strings.mjs")
if ($LASTEXITCODE -ne 0) {
    Write-Host "VERIFY FAILED (string generation exit $LASTEXITCODE)"
    exit $LASTEXITCODE
}

$tasks = @()
if ($Fast) {
    $tasks += "assembleDebug"
} else {
    if (-not $SkipTests) { $tasks += "testDebugUnitTest" }
    $tasks += "assembleDebug"
    if ($Lint) { $tasks += "lintDebug" }
}

$mode = if ($Fast) { " (fast: APK only, tests skipped)" } else { "" }
Write-Host ("== verify: " + ($tasks -join " ") + $mode + " ==")
& $gradle -p android @tasks --console=plain
$code = $LASTEXITCODE
if ($code -ne 0) {
    Write-Host "VERIFY FAILED (gradle exit $code)"
    exit $code
}

$apk = Join-Path $projectRoot "android\app\build\outputs\apk\debug\app-debug.apk"
if (Test-Path $apk) {
    $size = [math]::Round((Get-Item $apk).Length / 1KB, 0)
    if ($Fast) {
        Write-Host ("FAST OK - app-debug.apk ({0} KB) - tests were NOT run; run the full gate before committing" -f $size)
    } else {
        Write-Host ("VERIFY OK - app-debug.apk ({0} KB)" -f $size)
    }
} else {
    Write-Host "VERIFY OK (tests/build succeeded; APK not found at expected path)"
}

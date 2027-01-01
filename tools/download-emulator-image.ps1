# download-emulator-image.ps1
# Wrapper around download-file.ps1 for the Android 35 google_apis x86_64 image.
#
# Correct source (discovered from the original project downloader and verified
# with a HEAD request: Content-Length 1738815903, Accept-Ranges: bytes):
#   https://dl.google.com/android/repository/sys-img/google_apis/x86_64-35_r09.zip
#
# First-time recovery of the old part0.bin/part0.bin.next/part1..5 layout:
#   powershell -ExecutionPolicy Bypass -File tools\salvage-legacy-parts.ps1
#
# Normal use (resume / verify / assemble / extract into the SDK):
#   powershell -ExecutionPolicy Bypass -File tools\download-emulator-image.ps1
#   powershell -ExecutionPolicy Bypass -File tools\download-emulator-image.ps1 -VerifyOnly
#
# Generic downloads for other projects: use tools\download-file.ps1 directly.

param(
    [switch]$VerifyOnly,
    [switch]$Force,
    [switch]$RemoveSegments,
    [int]$Parts = 6
)

$ErrorActionPreference = "Stop"
$engine = Join-Path $PSScriptRoot "download-file.ps1"
$sdk = Join-Path $env:LOCALAPPDATA "Android\Sdk"
$dl = Join-Path $sdk ".downloads"

$params = @{
    Url           = "https://dl.google.com/android/repository/sys-img/google_apis/x86_64-35_r09.zip"
    Total         = 1738815903
    Parts         = $Parts
    WorkDir       = $dl
    Output        = Join-Path $dl "x86_64-35_r09.zip"
    ExtractZipTo  = Join-Path $sdk "system-images\android-35\google_apis\x86_64"
}
if ($VerifyOnly)       { $params.VerifyOnly = $true }
if ($Force)            { $params.Force = $true }
if ($RemoveSegments)   { $params.RemoveSegments = $true }

& $engine @params
exit $LASTEXITCODE

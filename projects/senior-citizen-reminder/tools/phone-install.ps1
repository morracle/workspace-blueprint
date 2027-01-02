# phone-install.ps1 - send the fresh debug APK straight to Morad's phone over local adb Wi-Fi.
# No cloud or connectors. If no phone is connected over Wi-Fi, prints one line and exits 0.
#
# One-time pairing (details are not stored):
#   powershell -ExecutionPolicy Bypass -File tools\phone-install.ps1 -Pair -PairAddress <ip:pairport> -Code <6 digits> -ConnectAddress <ip:port>
param(
    [switch]$Pair,
    [string]$PairAddress,
    [string]$Code,
    [string]$ConnectAddress
)
$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root "android\app\build\outputs\apk\debug\app-debug.apk"

if ($Pair) {
    if (-not $PairAddress -or -not $Code) { Write-Host "Usage: -Pair -PairAddress <ip:pairport> -Code <code> [-ConnectAddress <ip:port>]"; exit 1 }
    & adb pair $PairAddress $Code | Out-Host
    if ($ConnectAddress) { & adb connect $ConnectAddress | Out-Host }
    exit $LASTEXITCODE
}

$phones = @()
foreach ($line in (& adb devices)) {
    if ($line -match "^(\d+\.\d+\.\d+\.\d+:\d+)\s+device\s*$") { $phones += $Matches[1] }
}
if ($phones.Count -eq 0) {
    Write-Host "phone-install: no phone connected over adb Wi-Fi; skipped."
    exit 0
}
if (-not (Test-Path $apk)) { Write-Host "phone-install: APK not found at $apk"; exit 1 }
$failed = $false
foreach ($p in $phones) {
    $out = & adb -s $p install -r $apk 2>&1
    Write-Host ("phone-install: {0} -> {1}" -f $p, ("$out").Trim())
    if ("$out" -notmatch "Success") { $failed = $true }
}
if ($failed) { exit 1 }
exit 0

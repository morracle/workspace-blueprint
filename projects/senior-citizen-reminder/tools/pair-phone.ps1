# pair-phone.ps1 - Pair an Android phone over Wi-Fi using a local QR code (like Android Studio).
# No online QR services; uses local Node qrcode package under tools/.
# Fallback manual code pairing remains in tools\phone-install.ps1 -Pair.
param(
    [int]$TimeoutSeconds = 120,
    [switch]$NoOpen,
    [string]$OutPng = ""
)

$ErrorActionPreference = "Stop"
$toolsDir = $PSScriptRoot

# 1. Verify adb mDNS support first
$mdnsCheck = (& adb mdns check 2>&1) | Out-String
if ($LASTEXITCODE -ne 0 -or $mdnsCheck -notmatch "mdns daemon version") {
    Write-Host "pair-phone: adb mDNS is not available on this PC."
    Write-Host "Details: $($mdnsCheck.Trim())"
    Write-Host "Ensure Android platform-tools (adb 31+) is installed and mDNS is enabled, or use the manual fallback:"
    Write-Host "  powershell -ExecutionPolicy Bypass -File tools\phone-install.ps1 -Pair -PairAddress <ip:port> -Code <6 digits> -ConnectAddress <ip:port>"
    exit 1
}

# Ensure local qrcode dependency is installed
$qrMod = Join-Path $toolsDir "node_modules\qrcode"
if (-not (Test-Path $qrMod)) {
    Write-Host "pair-phone: installing local qrcode package under tools/..."
    Push-Location $toolsDir
    try {
        & npm install --no-audit --no-fund | Out-Host
    } finally {
        Pop-Location
    }
}

# 2. Generate random service name and password (same scheme as Android Studio)
function New-RandomToken([int]$len, [string]$chars) {
    $rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
    $bytes = New-Object byte[] $len
    $rng.GetBytes($bytes)
    $sb = New-Object System.Text.StringBuilder
    foreach ($b in $bytes) { [void]$sb.Append($chars[$b % $chars.Length]) }
    return $sb.ToString()
}

$serviceName = "studio-" + (New-RandomToken 10 "abcdefghjkmnpqrstuvwxyz23456789")
$password    = New-RandomToken 12 "ABCDEFGHJKLMNPQRSTUVWXYZabcdefghijkmnopqrstuvwxyz23456789"
$payload     = "WIFI:T:ADB;S:$serviceName;P:$password;;"

if (-not $OutPng) {
    $OutPng = Join-Path $env:TEMP ("nseet-pair-" + $serviceName + ".png")
}

& node (Join-Path $toolsDir "render-qr.mjs") $payload $OutPng
if ($LASTEXITCODE -ne 0 -or -not (Test-Path $OutPng)) {
    Write-Host "pair-phone: failed to generate QR PNG."
    exit 1
}

Write-Host ""
Write-Host "QR code ready: $OutPng"
Write-Host "On your phone: Settings -> Developer options -> Wireless debugging -> Pair device with QR code."
Write-Host "Make sure the phone and PC are on the same Wi-Fi network."
Write-Host "Waiting up to $TimeoutSeconds seconds for '$serviceName'..."

if (-not $NoOpen) {
    $htmlPath = [System.IO.Path]::ChangeExtension($OutPng, ".html")
    $pngUri = (New-Object System.Uri($OutPng)).AbsoluteUri
    $html = @(
        '<!doctype html><html><head><meta charset="utf-8"><title>Nseet - Pair Phone via QR</title>',
        '<style>html,body{margin:0;height:100%;background:#0f172a;color:#f8fafc;font-family:system-ui,sans-serif;display:flex;align-items:center;justify-content:center}.box{text-align:center;padding:32px}img{background:#fff;border-radius:16px;width:min(72vh,72vw,680px);height:auto;box-shadow:0 20px 60px rgba(0,0,0,.5)}h1{font-size:24px;margin:0 0 12px}p{font-size:16px;color:#cbd5e1;margin:12px 0 0}</style></head>',
        ('<body><div class="box"><h1>Scan with Wireless debugging &rarr; Pair device with QR code</h1><img src="' + $pngUri + '" alt="ADB QR pairing code" /><p>Phone and PC must be on the same Wi-Fi network. Close this window once paired.</p></div></body></html>')
    ) -join "`n"
    [IO.File]::WriteAllText($htmlPath, $html, [Text.UTF8Encoding]::new($false))
    Start-Process $htmlPath
}

# 3. Poll adb mdns services for _adb-tls-pairing._tcp with our service name
$deadline = (Get-Date).AddSeconds($TimeoutSeconds)
$pairAddr = $null
while ((Get-Date) -lt $deadline) {
    $lines = & adb mdns services 2>&1
    foreach ($line in $lines) {
        if ($line -match [regex]::Escape($serviceName) -and $line -match "_adb-tls-pairing\._tcp" -and $line -match "(\d+\.\d+\.\d+\.\d+:\d+)") {
            $pairAddr = $Matches[1]
            break
        }
    }
    if ($pairAddr) { break }
    Start-Sleep -Milliseconds 1000
}

if (-not $pairAddr) {
    Write-Host "pair-phone: timed out after $TimeoutSeconds seconds waiting for phone to scan the QR code."
    exit 1
}

Write-Host "pair-phone: found pairing service at $pairAddr - pairing..."
$pairOut = (& adb pair $pairAddr $password 2>&1) | Out-String
Write-Host $pairOut.Trim()
if ($LASTEXITCODE -ne 0 -or $pairOut -notmatch "Successfully paired") {
    Write-Host "pair-phone: adb pair failed."
    exit 1
}

# 4. Wait for _adb-tls-connect._tcp and connect
$connectDeadline = (Get-Date).AddSeconds(30)
$connectAddr = $null
while ((Get-Date) -lt $connectDeadline) {
    $lines = & adb mdns services 2>&1
    foreach ($line in $lines) {
        if ($line -match "_adb-tls-connect\._tcp" -and $line -match "(\d+\.\d+\.\d+\.\d+:\d+)") {
            $connectAddr = $Matches[1]
            break
        }
    }
    if ($connectAddr) { break }
    Start-Sleep -Milliseconds 1000
}

if (-not $connectAddr) {
    Write-Host "pair-phone: paired, but timed out waiting for _adb-tls-connect._tcp. Re-toggle Wireless debugging if needed."
    exit 1
}

& adb connect $connectAddr | Out-Host
Write-Host "Phone connected"
& powershell -ExecutionPolicy Bypass -File (Join-Path $toolsDir "phone-install.ps1")
exit $LASTEXITCODE

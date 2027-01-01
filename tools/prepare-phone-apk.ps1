# prepare-phone-apk.ps1
# Copies the tested debug APK to a phone-friendly file name in Downloads,
# verifies it, and locates LocalSend. ASCII-only for Windows PowerShell 5.1.
$ErrorActionPreference = "Stop"

$proj = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\projects\senior-citizen-reminder"
$apk  = Join-Path $proj "android\app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $apk)) { throw "APK not found: $apk" }

$dl = Join-Path $env:USERPROFILE "Downloads"
if (-not (Test-Path $dl)) { $dl = $env:USERPROFILE }
$dest = Join-Path $dl "Nseet-0.1.0-debug.apk"
Copy-Item $apk $dest -Force

$fi = Get-Item $dest
$sha = (Get-FileHash $dest -Algorithm SHA256).Hash
Write-Host ("APK_PATH   : " + $dest)
Write-Host ("APK_SIZE   : " + $fi.Length + " bytes (" + [math]::Round($fi.Length / 1MB, 2) + " MB)")
Write-Host ("APK_SHA256 : " + $sha)

$bt = Join-Path $env:LOCALAPPDATA "Android\Sdk\build-tools\35.0.0"
$aapt2 = Join-Path $bt "aapt2.exe"
if (Test-Path $aapt2) {
    Write-Host "== BADGING =="
    & $aapt2 dump badging $dest 2>$null |
        Select-String -Pattern "^package:|sdkVersion:|targetSdkVersion:|native-code:|application-label:" |
        Select-Object -First 8 | ForEach-Object { Write-Host $_.Line }
}
$apksigner = Join-Path $bt "apksigner.bat"
if (Test-Path $apksigner) {
    Write-Host "== SIGNATURE =="
    & $apksigner verify --verbose $dest 2>&1 | Select-Object -First 6 | ForEach-Object { Write-Host $_ }
}

Write-Host "== LOCALSEND =="
$candidates = @(
    (Join-Path $env:LOCALAPPDATA "Programs\LocalSend\localsend_app.exe"),
    (Join-Path $env:ProgramFiles "LocalSend\localsend_app.exe"),
    (Join-Path ${env:ProgramFiles(x86)} "LocalSend\localsend_app.exe")
)
$found = $candidates | Where-Object { $_ -and (Test-Path $_) } | Select-Object -First 1
$cmd = Get-Command localsend -ErrorAction SilentlyContinue
if ($cmd)  { Write-Host ("LOCALSEND_PATH : " + $cmd.Source) }
if ($found) { Write-Host ("LOCALSEND_EXE  : " + $found) }
$lnks = Get-ChildItem -Path `
    (Join-Path $env:APPDATA "Microsoft\Windows\Start Menu\Programs"), `
    (Join-Path $env:ProgramData "Microsoft\Windows\Start Menu\Programs") `
    -Recurse -Filter "*LocalSend*.lnk" -ErrorAction SilentlyContinue | Select-Object -First 3
foreach ($l in $lnks) { Write-Host ("LOCALSEND_LNK  : " + $l.FullName) }
if (-not $found -and -not $cmd -and -not $lnks) { Write-Host "LOCALSEND_NOT_FOUND" }

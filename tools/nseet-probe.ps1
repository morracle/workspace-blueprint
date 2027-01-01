# nseet-probe.ps1 - clear logcat, tap, wait, collect NseetFB logs + screenshot + UI.
param(
    [Parameter(Mandatory = $true)][int]$X,
    [Parameter(Mandatory = $true)][int]$Y,
    [string]$Name = "probe",
    [int]$WaitSec = 3,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$dir = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\shots"
New-Item -ItemType Directory -Force -Path $dir | Out-Null

& $adb -s $Serial logcat -c
& $adb -s $Serial shell input tap $X $Y
Start-Sleep -Seconds $WaitSec

$logs = (& $adb -s $Serial logcat -d 2>$null | Out-String) -split "`n"
$fb = $logs | Where-Object { $_ -match "NseetFB|AndroidRuntime|FATAL" }
Write-Host "===== feedback/crash logs ====="
if ($fb) { $fb | Select-Object -Last 40 | ForEach-Object { Write-Host $_.TrimEnd() } }
else { Write-Host "(no NseetFB / crash lines)" }

$shot = Join-Path $dir ($Name + ".png")
& $adb -s $Serial shell screencap -p /sdcard/p.png
& $adb -s $Serial pull /sdcard/p.png $shot | Out-Null
& $adb -s $Serial shell rm /sdcard/p.png 2>$null

$uiLocal = Join-Path $dir ($Name + "-ui.xml")
& $adb -s $Serial shell uiautomator dump /sdcard/u.xml | Out-Null
& $adb -s $Serial pull /sdcard/u.xml $uiLocal | Out-Null
& $adb -s $Serial shell rm /sdcard/u.xml 2>$null
Write-Host ("shot: " + $shot)
Write-Host ("ui:   " + $uiLocal)

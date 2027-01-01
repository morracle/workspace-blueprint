# nseet-tap.ps1 - tap coordinates, wait, then capture screenshot + UI dump.
param(
    [Parameter(Mandatory = $true)][int]$X,
    [Parameter(Mandatory = $true)][int]$Y,
    [string]$Name = "tap",
    [int]$WaitSec = 2,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
& $adb -s $Serial shell input tap $X $Y
Start-Sleep -Seconds $WaitSec

$dir = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\shots"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$devicePath = "/sdcard/nseet_shot.png"
$local = Join-Path $dir ($Name + ".png")
& $adb -s $Serial shell screencap -p $devicePath
& $adb -s $Serial pull $devicePath $local | Out-Null
& $adb -s $Serial shell rm $devicePath 2>$null

$uiDevice = "/sdcard/nseet_ui.xml"
$uiLocal = Join-Path $dir "ui.xml"
& $adb -s $Serial shell uiautomator dump $uiDevice | Out-Null
& $adb -s $Serial pull $uiDevice $uiLocal | Out-Null
& $adb -s $Serial shell rm $uiDevice 2>$null

Write-Host ("shot: " + $local)
Write-Host ("ui:   " + $uiLocal)

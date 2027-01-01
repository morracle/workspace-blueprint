# nseet-shot.ps1 - capture an emulator screenshot and pull it into tools/shots.
param(
    [Parameter(Mandatory = $true)][string]$Name,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$dir = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\shots"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$devicePath = "/sdcard/nseet_shot.png"
$local = Join-Path $dir ($Name + ".png")
& $adb -s $Serial shell screencap -p $devicePath
& $adb -s $Serial pull $devicePath $local | Out-Null
& $adb -s $Serial shell rm $devicePath 2>$null
if (Test-Path $local) { Write-Host $local } else { Write-Host "SCREENSHOT FAILED"; exit 1 }

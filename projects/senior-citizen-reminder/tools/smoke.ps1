# smoke.ps1 - install the debug APK on emulator-5554, open the main screens through the
# debug-only test shortcuts (no scrolling), take screenshots, and fail on FATAL / ANR.
# Usage: powershell -ExecutionPolicy Bypass -File tools\smoke.ps1
param(
    [string]$Serial = "emulator-5554",
    [string]$OutDir = "$env:TEMP\nseet-smoke"
)
$ErrorActionPreference = "Continue"
$root = Split-Path -Parent $PSScriptRoot
$apk = Join-Path $root "android\app\build\outputs\apk\debug\app-debug.apk"
if (-not (Test-Path $apk)) { Write-Host "SMOKE FAILED: APK not found at $apk"; exit 1 }
New-Item -ItemType Directory -Force $OutDir | Out-Null
$adb = "adb"
function Shot($name) {
    Start-Sleep -Seconds 2
    & $adb -s $Serial shell screencap -p /sdcard/smoke.png | Out-Null
    & $adb -s $Serial pull /sdcard/smoke.png (Join-Path $OutDir "$name.png") | Out-Null
    $act = (& $adb -s $Serial shell dumpsys activity activities | Select-String "topResumedActivity|mResumedActivity" | Select-Object -First 1)
    Write-Host ("  {0}: {1}" -f $name, ("$act").Trim())
}
function Dbg([string[]]$extra) {
    & $adb -s $Serial shell am broadcast -n com.nseet.app/.DebugReceiver -a com.nseet.app.DEBUG @extra | Out-Null
    Start-Sleep -Seconds 2
}

& $adb -s $Serial install -r $apk | Out-Host
& $adb -s $Serial logcat -c
& $adb -s $Serial shell am start -W -n com.nseet.app/.MainActivity | Out-Null
Shot "1-home"

Dbg @("--es", "cmd", "clear")
Dbg @("--es", "cmd", "create", "--es", "durations", "10,20,30")
Shot "2-three-reminders"
Dbg @("--es", "cmd", "select", "--es", "value", "2")
Shot "3-reminder-card-selected"
Dbg @("--es", "cmd", "settings")
Shot "4-settings"
Dbg @("--es", "cmd", "alarm")
Shot "5-alarm"
& $adb -s $Serial shell input keyevent KEYCODE_BACK
Dbg @("--es", "cmd", "playback")
Shot "6-playback"
& $adb -s $Serial shell input keyevent KEYCODE_BACK
Dbg @("--es", "cmd", "home")

$bad = & $adb -s $Serial logcat -d | Select-String -Pattern "FATAL EXCEPTION|ANR in com.nseet.app|No valid video file descriptor"
Write-Host "Screenshots: $OutDir"
if ($bad) {
    $bad | ForEach-Object { Write-Host $_.Line }
    Write-Host "SMOKE FAILED"
    exit 1
}
Write-Host "SMOKE OK - no FATAL or ANR in logcat"
exit 0

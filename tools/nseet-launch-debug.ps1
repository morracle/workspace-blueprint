# nseet-launch-debug.ps1 - start MainActivity explicitly and report focus + crashes.
param([string]$Serial = "emulator-5554")
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"

& $adb -s $Serial logcat -c
& $adb -s $Serial shell am start -n com.nseet.app/.MainActivity
Start-Sleep -Seconds 5

Write-Host "== focus =="
& $adb -s $Serial shell dumpsys activity activities | Select-String "topResumedActivity" | Select-Object -First 1

Write-Host "== crashes / errors =="
$logs = & $adb -s $Serial logcat -d 2>$null | Out-String
$lines = $logs -split "`n" | Where-Object { $_ -match "AndroidRuntime|FATAL|nseet|ToneGenerator|Vibrator|SpeechRecognizer" }
$lines | Select-Object -Last 60 | ForEach-Object { Write-Host $_ }

# nseet-deploy.ps1 - install the debug APK on the running emulator, grant perms, launch.
param([string]$Serial = "emulator-5554")
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$apk = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\projects\senior-citizen-reminder\android\app\build\outputs\apk\debug\app-debug.apk"

Write-Host "== install =="
& $adb -s $Serial install -r $apk
Write-Host ("install exit: " + $LASTEXITCODE)

foreach ($perm in @(
    "android.permission.RECORD_AUDIO",
    "android.permission.CAMERA",
    "android.permission.POST_NOTIFICATIONS"
)) {
    & $adb -s $Serial shell pm grant com.nseet.app $perm 2>$null
    Write-Host ("granted " + $perm + " (exit " + $LASTEXITCODE + ")")
}

Write-Host "== launch =="
& $adb -s $Serial shell monkey -p com.nseet.app -c android.intent.category.LAUNCHER 1
Start-Sleep -Seconds 4
Write-Host "== current focus =="
& $adb -s $Serial shell dumpsys activity activities | Select-String "mResumedActivity|topResumedActivity" | Select-Object -First 2

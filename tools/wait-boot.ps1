# wait-boot.ps1 - block until the emulator reports boot_completed (or timeout).
param([int]$TimeoutSec = 240)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { $adb = "adb" }

Write-Host "Waiting for device..."
& $adb wait-for-device
$deadline = (Get-Date).AddSeconds($TimeoutSec)
$booted = $false
while ((Get-Date) -lt $deadline) {
    $state = (& $adb shell getprop sys.boot_completed 2>$null | Out-String).Trim()
    $anim  = (& $adb shell getprop init.svc.bootanim 2>$null | Out-String).Trim()
    if ($state -eq "1") { $booted = $true; break }
    Start-Sleep -Seconds 4
}
if ($booted) {
    Write-Host "BOOT COMPLETE (bootanim=$anim)"
    & $adb devices
} else {
    Write-Host "TIMEOUT waiting for boot_completed"
    & $adb devices
    exit 1
}

# nseet-scroll.ps1 - swipe up N times inside the settings scroll area, then dump report.
param(
    [string]$Name = "scrolled",
    [int]$Swipes = 2,
    [int]$FromY = 1950,
    [int]$ToY = 750,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
for ($i = 0; $i -lt $Swipes; $i++) {
    & $adb -s $Serial shell input swipe 540 $FromY 540 $ToY 280 | Out-Null
    Start-Sleep -Milliseconds 700
}
& powershell -ExecutionPolicy Bypass -File "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\nseet-dump.ps1" -Name $Name -Serial $Serial

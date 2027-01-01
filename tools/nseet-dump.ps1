# nseet-dump.ps1 - dump current UI to shots/<Name>.xml + UTF-8 report <Name>-report.txt
param(
    [Parameter(Mandatory = $true)][string]$Name,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$dir = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\shots"
New-Item -ItemType Directory -Force -Path $dir | Out-Null
$xml = Join-Path $dir ($Name + ".xml")
$report = Join-Path $dir ($Name + "-report.txt")
& $adb -s $Serial shell uiautomator dump /sdcard/u.xml | Out-Null
& $adb -s $Serial pull /sdcard/u.xml $xml | Out-Null
& $adb -s $Serial shell rm /sdcard/u.xml 2>$null
$node = "node"
& $node "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\ui-report.mjs" $xml $report
Write-Host $report

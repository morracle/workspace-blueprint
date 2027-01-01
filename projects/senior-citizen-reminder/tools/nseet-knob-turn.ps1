# nseet-knob-turn.ps1 - screen-record a slow clockwise knob drag and save frames (ASCII only).
param(
    [Parameter(Mandatory = $true)][string]$Prefix,
    [string]$Serial = "emulator-5554"
)
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$shots = "C:\Users\Morad\Documents\Default Project\workspace-blueprint\tools\shots"
$pkg = "com.nseet.app"
function SetPrefs([string]$lang, [string]$mode, [string]$hc) {
    & $adb -s $Serial shell am force-stop $pkg
    $xml = & $adb -s $Serial shell run-as $pkg cat shared_prefs/nseet.xml
    $text = ($xml -join "`n")
    $text = [regex]::Replace($text, '&quot;lang&quot;:&quot;[a-z]+&quot;', ('&quot;lang&quot;:&quot;' + $lang + '&quot;'))
    $text = [regex]::Replace($text, '&quot;mode&quot;:&quot;[a-z]+&quot;', ('&quot;mode&quot;:&quot;' + $mode + '&quot;'))
    $text = [regex]::Replace($text, '&quot;highContrast&quot;:(true|false)', ('&quot;highContrast&quot;:' + $hc))
    $tmp = Join-Path $env:TEMP "nseet-prefs.xml"
    [IO.File]::WriteAllText($tmp, $text, (New-Object Text.UTF8Encoding $false))
    & $adb -s $Serial push $tmp /data/local/tmp/nseet-prefs.xml | Out-Null
    & $adb -s $Serial shell run-as $pkg cp /data/local/tmp/nseet-prefs.xml shared_prefs/nseet.xml
}
$combos = @(
    @("dark", "en", "dark", "false"),
    @("dark", "ar", "dark", "false"),
    @("light", "en", "light", "false"),
    @("light", "ar", "light", "false"),
    @("hc", "en", "dark", "true"),
    @("hc", "ar", "dark", "true")
)
foreach ($c in $combos) {
    $tag = $c[0] + "-" + $c[1]
    SetPrefs $c[1] $c[2] $c[3]
    & $adb -s $Serial shell am start -n "$pkg/.MainActivity" | Out-Null
    Start-Sleep -Seconds 3
    & $adb -s $Serial shell input swipe 30 800 30 2000 300
    Start-Sleep -Seconds 1
    & $adb -s $Serial shell uiautomator dump /sdcard/u.xml | Out-Null
    $x = (& $adb -s $Serial shell cat /sdcard/u.xml) -join ""
    $m = [regex]::Match($x, '<node[^>]*class="android.widget.SeekBar"[^>]*>')
    if (-not $m.Success) { $m = [regex]::Match($x, '<node[^>]*SeekBar[^>]*>') }
    $b = [regex]::Match($m.Value, 'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    $cx = ([int]$b.Groups[1].Value + [int]$b.Groups[3].Value) / 2
    $cy = ([int]$b.Groups[2].Value + [int]$b.Groups[4].Value) / 2
    $r = ([int]$b.Groups[3].Value - [int]$b.Groups[1].Value) * 0.40
    $cmds = @()
    $steps = 28
    for ($i = 0; $i -le $steps; $i++) {
        $deg = 150 + (240 * $i / $steps)
        $a = $deg * [math]::PI / 180
        $px = [int]($cx + $r * [math]::Cos($a)); $py = [int]($cy + $r * [math]::Sin($a))
        if ($i -eq 0) { $cmds += "input motionevent DOWN $px $py" }
        $cmds += "input motionevent MOVE $px $py"
        $cmds += "sleep 0.15"
    }
    $cmds += "input motionevent UP $px $py"
    $script = ($cmds -join "; ")
    & $adb -s $Serial shell rm -f /sdcard/knob.mp4
    $rec = Start-Process -FilePath $adb -ArgumentList "-s", $Serial, "shell", "screenrecord", "--time-limit", "12", "/sdcard/knob.mp4" -PassThru -WindowStyle Hidden
    Start-Sleep -Seconds 2
    & $adb -s $Serial shell $script
    Start-Sleep -Seconds 2
    & $adb -s $Serial shell pkill -INT screenrecord
    Start-Sleep -Seconds 2
    $local = Join-Path $shots ($Prefix + "-knobturn-" + $tag + ".mp4")
    & $adb -s $Serial pull /sdcard/knob.mp4 $local | Out-Null
    Write-Host ("recorded " + $local + " knob center " + $cx + "," + $cy)
}
& $adb -s $Serial shell am force-stop $pkg

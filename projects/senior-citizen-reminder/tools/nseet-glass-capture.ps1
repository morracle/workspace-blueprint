# nseet-glass-capture.ps1 - capture before/after screenshots for glass v2 (ASCII only).
param(
    [Parameter(Mandatory = $true)][string]$Prefix,
    [string]$Serial = "emulator-5554"
)
$ErrorActionPreference = "Continue"
$adb = Join-Path $env:LOCALAPPDATA "Android\Sdk\platform-tools\adb.exe"
$root = "C:\Users\Morad\Documents\Default Project\workspace-blueprint"
$shots = Join-Path $root "tools\shots"
$pkg = "com.nseet.app"

function Focus { (& $adb -s $Serial shell "dumpsys window | grep mCurrentFocus") -join " " }
function Shot([string]$name) {
    & $adb -s $Serial shell screencap -p /sdcard/nseet_shot.png
    & $adb -s $Serial pull /sdcard/nseet_shot.png (Join-Path $shots ($name + ".png")) | Out-Null
    Write-Host ("shot " + $name)
}
function DumpText([string]$name) {
    & $adb -s $Serial shell uiautomator dump /sdcard/u.xml | Out-Null
    $local = Join-Path $shots ($name + ".xml")
    & $adb -s $Serial pull /sdcard/u.xml $local | Out-Null
    return (Get-Content $local -Raw -Encoding utf8)
}
function BoundsOf([string]$xml, [string]$pattern) {
    $m = [regex]::Match($xml, '<node[^>]*' + $pattern + '[^>]*>')
    if (-not $m.Success) { return $null }
    $b = [regex]::Match($m.Value, 'bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"')
    if (-not $b.Success) { return $null }
    return @([int]$b.Groups[1].Value, [int]$b.Groups[2].Value, [int]$b.Groups[3].Value, [int]$b.Groups[4].Value)
}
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
function Launch {
    & $adb -s $Serial shell am start -n "$pkg/.MainActivity" | Out-Null
    Start-Sleep -Seconds 3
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
    Launch
    & $adb -s $Serial shell input swipe 30 800 30 2000 300
    Start-Sleep -Seconds 1
    Shot ($Prefix + "-home-" + $tag)

    # Knob while turning: slow drag along the lower-left of the dial, capture mid-drag.
    $xml = DumpText ($Prefix + "-home-" + $tag)
    $k = BoundsOf $xml 'class="android.widget.SeekBar"'
    if ($k -ne $null) {
        $cx = ($k[0] + $k[2]) / 2; $cy = ($k[1] + $k[3]) / 2; $r = ($k[2] - $k[0]) * 0.40
        # Drag clockwise from the lower-left end (5 min) toward the right, so the knob is mid-turn.
        $sx = [int]($cx - $r * 0.80); $sy = [int]($cy + $r * 0.62)
        $ex = [int]($cx + $r * 0.55); $ey = [int]($cy + $r * 0.84)
        $job = Start-Job -ArgumentList $adb, $Serial, $sx, $sy, $ex, $ey -ScriptBlock {
            param($adb, $Serial, $sx, $sy, $ex, $ey)
            & $adb -s $Serial shell input swipe $sx $sy $ex $ey 6000
        }
        Start-Sleep -Milliseconds 3600
        Shot ($Prefix + "-knobturn-" + $tag)
        Wait-Job $job | Out-Null
        Remove-Job $job
        Start-Sleep -Milliseconds 500
        $xml = DumpText ($Prefix + "-knobturn-" + $tag)
        $d = [regex]::Match($xml, 'SeekBar[^>]*content-desc="([^"]*)"')
        if (-not $d.Success) { $d = [regex]::Match($xml, 'content-desc="([^"]*)"[^>]*class="android.widget.SeekBar"') }
        Write-Host ("knob " + $tag + ": " + $d.Groups[1].Value)
    } else { Write-Host ("knob not found " + $tag) }

    # Reminder card: scroll down with a swipe at the left edge (not on the knob).
    & $adb -s $Serial shell input swipe 30 1900 30 800 400
    Start-Sleep -Seconds 1
    Shot ($Prefix + "-card-" + $tag)

    # Settings: relaunch home, focus the Settings button with DPAD and activate it.
    Launch
    & $adb -s $Serial shell input swipe 30 800 30 2000 300
    Start-Sleep -Seconds 1
    $opened = $false
    for ($i = 0; $i -lt 6 -and -not $opened; $i++) {
        & $adb -s $Serial shell input keyevent KEYCODE_DPAD_RIGHT
        Start-Sleep -Milliseconds 300
        & $adb -s $Serial shell input keyevent KEYCODE_DPAD_CENTER
        Start-Sleep -Seconds 1
        if ((Focus) -match "SettingsActivity") { $opened = $true }
    }
    if (-not $opened) {
        for ($i = 0; $i -lt 6 -and -not $opened; $i++) {
            & $adb -s $Serial shell input keyevent KEYCODE_DPAD_LEFT
            Start-Sleep -Milliseconds 300
            & $adb -s $Serial shell input keyevent KEYCODE_DPAD_CENTER
            Start-Sleep -Seconds 1
            if ((Focus) -match "SettingsActivity") { $opened = $true }
        }
    }
    Write-Host ("settings " + $tag + " opened=" + $opened)
    Shot ($Prefix + "-settings-" + $tag)
    & $adb -s $Serial shell input keyevent KEYCODE_BACK
    Start-Sleep -Seconds 1
}
& $adb -s $Serial shell am force-stop $pkg
Write-Host "done"

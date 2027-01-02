# dev-shortcuts.ps1 - short wrappers around the debug-only test shortcuts (debug builds only).
# Usage: .\tools\dev-shortcuts.ps1 <home|settings|alarm|playback|create|clear|lang|select> [value]
#   create 2,5,10   clear   lang en   select 2
param(
    [Parameter(Position = 0)][string]$Cmd = "home",
    [Parameter(Position = 1)][string]$Value = "",
    [string]$Serial = "emulator-5554"
)
$extra = @("--es", "cmd", $Cmd)
if ($Cmd -eq "create" -and $Value) { $extra += @("--es", "durations", $Value) }
elseif ($Value) { $extra += @("--es", "value", $Value) }
& adb -s $Serial shell am broadcast -n com.nseet.app/.DebugReceiver -a com.nseet.app.DEBUG @extra

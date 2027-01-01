# create-avd.ps1 - create the Nseet test AVD (idempotent-ish; --force overwrites).
. "C:\Users\Morad\Documents\Default Project\workspace-blueprint\projects\senior-citizen-reminder\tools\android-env.ps1" | Out-Null

$avdmanager = Join-Path $env:ANDROID_HOME "cmdline-tools\latest\bin\avdmanager.bat"
$pkg = "system-images;android-35;google_apis;x86_64"

# Pick a device profile that exists in this avdmanager; fall back to default.
$device = $null
try {
    $devices = & $avdmanager list device 2>$null | Out-String
    foreach ($candidate in @("pixel_6", "pixel_5", "pixel_4", "pixel")) {
        if ($devices -match ("id:\s*\d+\s+or\s+`"?" + [regex]::Escape($candidate) + "`"?")) { $device = $candidate; break }
        if ($devices -match [regex]::Escape($candidate)) { $device = $candidate; break }
    }
} catch { Write-Host "device list failed: $_" }
Write-Host ("Using device profile: " + $(if ($device) { $device } else { "<default>" }))

$args = @("create", "avd", "-n", "nseet35", "-k", $pkg, "--force")
if ($device) { $args += @("-d", $device) }
# "no" to the custom hardware profile prompt.
"no" | & $avdmanager @args
Write-Host ("avdmanager exit: " + $LASTEXITCODE)

$avdDir = Join-Path $env:USERPROFILE ".android\avd"
Get-ChildItem $avdDir -ErrorAction SilentlyContinue | ForEach-Object { Write-Host ("AVD file: " + $_.Name) }

# Resilient downloader for the Android 35 google_apis x86_64 emulator system image.
# sdkmanager's own downloader aborts on connection resets and loses everything; this splits
# the 1.74 GB zip into parallel resumable ranges, joins them, verifies the size, and extracts
# into the SDK's system-images folder so avdmanager/sdkmanager recognise it.
#
# Usage:  . .\tools\android-env.ps1 ; .\tools\download-emulator-image.ps1
param(
    [int]$Parts = 6,
    [string]$Url = "https://dl.google.com/android/repository/sys-img/google_apis/x86_64-35_r09.zip",
    [long]$Total = 1738815903
)

$ErrorActionPreference = "Stop"
$sdk = $env:ANDROID_HOME
if (-not $sdk) { $sdk = Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$dl = Join-Path $sdk ".downloads"
$zip = Join-Path $dl "x86_64-35_r09.zip"
$imgDir = Join-Path $sdk "system-images\android-35\google_apis\x86_64"
New-Item -ItemType Directory -Force -Path $dl | Out-Null
New-Item -ItemType Directory -Force -Path $imgDir | Out-Null

function Get-Len([string]$p) { if (Test-Path $p) { return (Get-Item $p).Length } else { return 0 } }

if ((Get-Len $zip) -ne $Total) {
    $chunk = [math]::Ceiling($Total / $Parts)
    $procs = @()
    for ($i = 0; $i -lt $Parts; $i++) {
        $start = [long]$i * $chunk
        $end = [math]::Min($Total - 1, $start + $chunk - 1)
        $expected = $end - $start + 1
        $part = Join-Path $dl ("part{0}.bin" -f $i)
        $log = Join-Path $dl ("part{0}.log" -f $i)
        # An existing part file is kept and resumed (so an interrupted run with the same -Parts continues).
        $p = $null
        if ((Get-Len $part) -eq 0) {
            # curl does not allow -C - together with -r, so each attempt asks for the remaining range explicitly.
            $args = "-sS --connect-timeout 20 --speed-limit 15000 --speed-time 40 -r $start-$end -o `"$part`" `"$Url`""
            $p = Start-Process -FilePath "curl.exe" -ArgumentList $args -PassThru -WindowStyle Hidden -RedirectStandardError $log
        } else {
            Write-Host ("part {0} exists ({1} bytes), resuming" -f $part, (Get-Len $part))
        }
        $procs += [pscustomobject]@{ Proc = $p; Part = $part; Expected = $expected; Start = $start; End = $end; Log = $log }
    }
    foreach ($x in $procs) {
        while ($x.Proc -and -not $x.Proc.HasExited) {
            Start-Sleep -Seconds 5
            if ((Get-Len $x.Part) -ge $x.Expected) { break }
        }
        # Resume loop: curl leaves the partial file behind when the connection drops; ask for what is left.
        $guard = 0
        while ((Get-Len $x.Part) -lt $x.Expected -and $guard -lt 200) {
            $guard++
            $cur = Get-Len $x.Part
            if ($cur -gt $x.Expected) { $cur = $x.Expected }
            $from = $x.Start + $cur
            Write-Host ("resume part {0} at {1}/{2}" -f $x.Start, $cur, $x.Expected)
            Start-Sleep -Seconds 2
            # curl -o truncates, so fetch the remaining bytes into a side file and append them.
            $next = $x.Part + ".next"
            Remove-Item $next -Force -ErrorAction SilentlyContinue
            $args = "-sS --connect-timeout 20 --speed-limit 15000 --speed-time 40 -r $from-$($x.End) -o `"$next`" `"$Url`""
            Start-Process -FilePath "curl.exe" -ArgumentList $args -Wait -WindowStyle Hidden -RedirectStandardError $x.Log
            if ((Get-Len $next) -gt 0) {
                $dst = [System.IO.File]::Open($x.Part, "Append", "Write")
                $src = [System.IO.File]::OpenRead($next)
                try { $src.CopyTo($dst, 4194304) } finally { $src.Dispose(); $dst.Dispose() }
                Remove-Item $next -Force -ErrorAction SilentlyContinue
            }
            if ((Get-Len $x.Part) -gt $x.Expected) {
                # Should not happen with a correct server; trim defensively.
                $fs = [System.IO.File]::Open($x.Part, "Open", "ReadWrite"); $fs.SetLength($x.Expected); $fs.Dispose()
            }
        }
        if ((Get-Len $x.Part) -ne $x.Expected) { throw ("part {0} incomplete: {1}/{2}" -f $x.Part, (Get-Len $x.Part), $x.Expected) }
    }
    # Join the parts in order.
    $out = [System.IO.File]::Create($zip)
    try {
        foreach ($x in $procs) {
            $in = [System.IO.File]::OpenRead($x.Part)
            try { $in.CopyTo($out, 4194304) } finally { $in.Dispose() }
        }
    } finally { $out.Dispose() }
    $got = Get-Len $zip
    Write-Host "joined zip: $got / $Total bytes"
    if ($got -ne $Total) { throw "size mismatch after join: $got vs $Total" }
    foreach ($x in $procs) { Remove-Item $x.Part -Force -ErrorAction SilentlyContinue }
}

# Extract. The zip holds files under x86_64/ (source.properties, system.img, ...).
Add-Type -AssemblyName System.IO.Compression.FileSystem
$tmp = Join-Path $dl "extract"
if (Test-Path $tmp) { Remove-Item -Recurse -Force $tmp }
[System.IO.Compression.ZipFile]::ExtractToDirectory($zip, $tmp)
$sp = Get-ChildItem $tmp -Recurse -Force -Filter "source.properties" | Select-Object -First 1
if (-not $sp) { throw "source.properties not found inside the zip" }
$src = $sp.Directory.FullName
Get-ChildItem $src -Force | Copy-Item -Destination $imgDir -Recurse -Force
Remove-Item -Recurse -Force $tmp
# avdmanager/sdkmanager look for source.properties in the image folder; it is inside the zip.
if (-not (Test-Path (Join-Path $imgDir "source.properties"))) {
    throw "extracted, but source.properties missing in $imgDir"
}
Write-Host "DONE: image installed in $imgDir"
Get-ChildItem $imgDir -Force | Select-Object Name, Length | Format-Table -AutoSize

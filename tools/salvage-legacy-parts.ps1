# salvage-legacy-parts.ps1
# One-time recovery for the Android 35 google_apis x86_64 image download.
#
# Background:
#   The original 6-segment downloader wrote part0.bin..part5.bin (each a prefix
#   of a fixed ~289.8 MB segment). A later single-stream resume attempt wrote
#   part0.bin.next as a contiguous tail starting right after part0.bin
#   (file offset = part0.bin length). That .next overlaps segments 1-3, so the
#   old "concatenate everything in filename order" assembly was wrong.
#
# This script:
#   1. Hash-probes part0.bin.next at several offsets against the live server
#      (start, 25/50/75%, tail) to prove it is the contiguous tail.
#   2. Rebuilds seg-00.bin..seg-05.bin (the download-file.ps1 layout):
#        seg00 = part0.bin + first slice of .next
#        seg01 = .next slice for segment 1
#        seg02 = .next slice for segment 2
#        seg03 = .next slice for segment 3 (partial; downloader finishes it)
#        seg04 = part4.bin (prefix; downloader finishes it)
#        seg05 = part5.bin (prefix; downloader finishes it)
#      part1/2/3.bin are NOT used: .next covers those segments contiguously.
#   3. Leaves all legacy files untouched (nothing is deleted).
#
# Usage: powershell -ExecutionPolicy Bypass -File tools\salvage-legacy-parts.ps1 [-Force]

param([switch]$Force)

$ErrorActionPreference = "Stop"
$url = "https://dl.google.com/android/repository/sys-img/google_apis/x86_64-35_r09.zip"
$total = 1738815903
$parts = 6
$chunk = [math]::Ceiling([double]$total / $parts)
$dl = Join-Path $env:LOCALAPPDATA "Android\Sdk\.downloads"
$oneMB = 1048576

function Get-Len([string]$p) { if (Test-Path $p) { return (Get-Item $p).Length } else { return 0 } }

function Get-LocalHash([string]$path, [long]$offset, [int]$len) {
    $fs = [System.IO.File]::OpenRead($path)
    try {
        $fs.Position = $offset
        $buf = New-Object byte[] $len
        $read = 0
        while ($read -lt $len) {
            $n = $fs.Read($buf, $read, $len - $read)
            if ($n -le 0) { break }
            $read += $n
        }
        if ($read -lt $len) { return "SHORT" }
        $sha = [System.Security.Cryptography.SHA256]::Create()
        try { return ([BitConverter]::ToString($sha.ComputeHash($buf, 0, $len)) -replace '-', '') }
        finally { $sha.Dispose() }
    } finally { $fs.Dispose() }
}

function Get-ServerHash([long]$start, [int]$len, [string]$tmp) {
    $end = $start + $len - 1
    if (Test-Path $tmp) { Remove-Item $tmp -Force }
    & curl.exe -sS -L --fail --connect-timeout 20 --retry 3 --retry-all-errors -r "$start-$end" -o $tmp $url 2>$null
    if ($LASTEXITCODE -ne 0 -or (Get-Len $tmp) -ne $len) { return $null }
    return (Get-FileHash $tmp -Algorithm SHA256).Hash
}

function Copy-Range([string]$src, [long]$srcOffset, [long]$count, [System.IO.Stream]$dst) {
    $fs = [System.IO.File]::OpenRead($src)
    try {
        $fs.Position = $srcOffset
        $buf = New-Object byte[] 4194304
        $remaining = $count
        while ($remaining -gt 0) {
            $toRead = [int]([math]::Min($buf.Length, $remaining))
            $n = $fs.Read($buf, 0, $toRead)
            if ($n -le 0) { throw "Unexpected EOF reading $src at $srcOffset" }
            $dst.Write($buf, 0, $n)
            $remaining -= $n
        }
    } finally { $fs.Dispose() }
}

$p0 = Join-Path $dl "part0.bin"
$nx = Join-Path $dl "part0.bin.next"
$p4 = Join-Path $dl "part4.bin"
$p5 = Join-Path $dl "part5.bin"
foreach ($f in @($p0, $nx, $p4, $p5)) {
    if (-not (Test-Path $f)) { throw "Missing required legacy file: $f" }
}
$p0len = Get-Len $p0
$nxLen = Get-Len $nx
Write-Host ("part0.bin = {0:N0} bytes; part0.bin.next = {1:N0} bytes; segment = {2:N0}" -f $p0len, $nxLen, $chunk)

# --- Step 1: sweep-verify .next -------------------------------------------------
$probe = Join-Path $dl "salvage-probe.bin"
$sweep = @(0L, [long]($nxLen * 0.25), [long]($nxLen * 0.5), [long]($nxLen * 0.75), ($nxLen - $oneMB))
Write-Host "Sweep-verifying part0.bin.next against server..."
foreach ($off in $sweep) {
    if ($off -lt 0 -or ($off + $oneMB) -gt $nxLen) { continue }
    $local = Get-LocalHash $nx $off $oneMB
    $serverStart = $p0len + $off
    $remote = Get-ServerHash $serverStart $oneMB $probe
    $ok = if ($remote -and $local -eq $remote) { "MATCH" } else { "FAIL" }
    Write-Host ("  .next offset {0,12:N0} -> server {1,12:N0} : {2}" -f $off, $serverStart, $ok)
    if ($ok -ne "MATCH") { throw "Sweep verification failed at .next offset $off. Do not salvage; investigate." }
}
Remove-Item $probe -Force -ErrorAction SilentlyContinue

# --- Step 2: build seg files ----------------------------------------------------
function SegPath([int]$i) { Join-Path $dl ("seg-{0:D2}.bin" -f $i) }
for ($i = 0; $i -lt $parts; $i++) {
    $sp = SegPath $i
    if ((Test-Path $sp) -and -not $Force) { throw "$sp already exists. Re-run with -Force to overwrite." }
}

# seg00 = part0.bin + .next[0 .. chunk-p0len)
$need0 = $chunk - $p0len
if ($need0 -lt 0) { throw "part0.bin larger than one segment; layout assumption wrong." }
Write-Host "Building seg-00.bin (part0 + $need0 bytes of .next)..."
Copy-Item $p0 (SegPath 0) -Force
$fs = [System.IO.File]::Open((SegPath 0), "Append", "Write")
try { Copy-Range $nx 0 $need0 $fs } finally { $fs.Dispose() }

# seg01 = .next[chunk-p0len .. 2chunk-p0len)
$o1 = $chunk - $p0len
Write-Host "Building seg-01.bin from .next offset $o1 ..."
$fs = [System.IO.File]::Create((SegPath 1))
try { Copy-Range $nx $o1 $chunk $fs } finally { $fs.Dispose() }

# seg02
$o2 = 2 * $chunk - $p0len
Write-Host "Building seg-02.bin from .next offset $o2 ..."
$fs = [System.IO.File]::Create((SegPath 2))
try { Copy-Range $nx $o2 $chunk $fs } finally { $fs.Dispose() }

# seg03 = .next[3chunk-p0len .. end)
$o3 = 3 * $chunk - $p0len
$count3 = $nxLen - $o3
if ($count3 -lt 0) { throw ".next does not reach segment 3 start; unexpected layout." }
Write-Host "Building seg-03.bin from .next offset $o3 ($count3 bytes)..."
$fs = [System.IO.File]::Create((SegPath 3))
try { Copy-Range $nx $o3 $count3 $fs } finally { $fs.Dispose() }

# seg04 / seg05 = existing prefixes
Write-Host "Copying part4.bin -> seg-04.bin, part5.bin -> seg-05.bin ..."
Copy-Item $p4 (SegPath 4) -Force
Copy-Item $p5 (SegPath 5) -Force

# --- Report ---------------------------------------------------------------------
Write-Host ""
Write-Host "Salvage complete. Segment status:"
for ($i = 0; $i -lt $parts; $i++) {
    $s = [long]$i * [long]$chunk
    $e = [math]::Min($total - 1, $s + [long]$chunk - 1)
    $expected = $e - $s + 1
    $len = Get-Len (SegPath $i)
    $state = if ($len -eq $expected) { "COMPLETE" } elseif ($len -lt $expected) { "prefix, $($expected - $len) bytes missing" } else { "OVERSIZED!" }
    Write-Host ("  seg-{0:D2}: {1,12:N0} / {2,12:N0}  {3}" -f $i, $len, $expected, $state)
}
Write-Host ""
Write-Host "Next: powershell -File tools\download-emulator-image.ps1 -VerifyOnly"
Write-Host "Then: powershell -File tools\download-emulator-image.ps1   (resumes + assembles + extracts)"

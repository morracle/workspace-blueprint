# download-file.ps1
# Resumable, segmented, VERIFIED large-file downloader for Windows (curl.exe based).
#
# Why this exists:
#   - sdkmanager / single-stream downloads drop on this machine and lose progress.
#   - WebClient throws on HTTP errors and silently saves 404 HTML bodies.
#   - Naive "append the tail to one file" resumes corrupt data when the byte offset
#     is wrong. This tool fixes the byte layout explicitly.
#
# Model:
#   - The file is split into -Parts fixed byte segments.
#   - WorkDir holds seg-00.bin, seg-01.bin, ... each a PREFIX of its segment.
#   - A manifest.json records Url/Total/Parts so a resume can never mix layouts.
#   - Each incomplete segment gets a worker process (-Worker mode) that downloads
#     its missing tail in small chunks with curl.exe and appends them.
#   - Before downloading, every existing segment prefix is hash-checked against
#     the server range it claims to belong to.
#   - Segments are concatenated into -Output and the final size is verified.
#   - Optional -ExtractZipTo extracts a ZIP and lifts a single top-level folder's
#     contents into the target (the Android system-image layout).
#
# Examples:
#   powershell -File tools\download-file.ps1 -Url https://host/big.zip -Parts 6 `
#     -WorkDir C:\dl -Output C:\dl\big.zip
#   powershell -File tools\download-file.ps1 -VerifyOnly -WorkDir C:\dl -Output C:\dl\big.zip
#
# Worker mode (internal; launched by the main process):
#   powershell -File download-file.ps1 -Worker -Index 3 -SegStart 869407953 -SegEnd 1159210603 `
#     -Url ... -WorkDir ...

[CmdletBinding()]
param(
    [string]$Url = "",
    [long]$Total = 0,
    [int]$Parts = 6,
    [string]$WorkDir = "",
    [string]$Output = "",
    [string]$ExtractZipTo = "",
    [int]$ChunkMB = 8,
    [switch]$Force,
    [switch]$VerifyOnly,
    [switch]$RemoveSegments,
    # --- worker mode ---
    [switch]$Worker,
    [int]$Index = -1,
    [long]$SegStart = 0,
    [long]$SegEnd = 0
)

$ErrorActionPreference = "Stop"
[Net.ServicePointManager]::SecurityProtocol = [Net.SecurityProtocolType]::Tls12

function Write-Log([string]$msg) {
    $line = "[{0}] {1}" -f (Get-Date -Format "HH:mm:ss"), $msg
    Write-Host $line
}

function Get-RemoteSize([string]$u) {
    # Primary: ranged GET for byte 0, parse Content-Range: bytes 0-0/TOTAL (also proves range support).
    $hdr = & curl.exe -sS -L --connect-timeout 20 -r 0-0 -D - -o NUL $u 2>$null
    foreach ($line in $hdr) {
        if ($line -match 'Content-Range:\s*bytes\s+\d+-\d+/(\d+)') { return [long]$Matches[1] }
        if ($line -match 'Content-Length:\s*(\d+)' -and $Matches[1] -ne "0") { $script:cl = [long]$Matches[1] }
    }
    if ($script:cl -gt 0) { return $script:cl }
    # Fallback: HEAD.
    $head = & curl.exe -sS -I -L --connect-timeout 20 $u 2>$null
    foreach ($line in $head) {
        if ($line -match 'Content-Length:\s*(\d+)') { return [long]$Matches[1] }
    }
    throw "Could not determine remote file size (server did not return Content-Range/Content-Length)."
}

function Get-SegmentRanges([long]$total, [int]$parts) {
    $chunk = [math]::Ceiling([double]$total / $parts)
    $ranges = @()
    for ($i = 0; $i -lt $parts; $i++) {
        $s = [long]$i * [long]$chunk
        $e = [math]::Min($total - 1, $s + [long]$chunk - 1)
        if ($s -gt $e) { break }
        $ranges += [pscustomobject]@{ Index = $i; Start = $s; End = $e; Expected = ($e - $s + 1) }
    }
    return $ranges
}

function Get-SegPath([string]$dir, [int]$i) {
    return Join-Path $dir ("seg-{0:D2}.bin" -f $i)
}

function Get-FileHashSlice([string]$path, [long]$offset, [int]$len) {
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
        if ($read -lt $len) { return $null }
        $sha = [System.Security.Cryptography.SHA256]::Create()
        try { return ([BitConverter]::ToString($sha.ComputeHash($buf, 0, $len)) -replace '-', '') }
        finally { $sha.Dispose() }
    } finally { $fs.Dispose() }
}

function Get-ServerSliceHash([string]$u, [long]$start, [int]$len, [string]$tmpFile) {
    $end = $start + $len - 1
    if (Test-Path $tmpFile) { Remove-Item $tmpFile -Force }
    & curl.exe -sS -L --fail --connect-timeout 20 --retry 3 --retry-all-errors -r "$start-$end" -o $tmpFile $u 2>$null
    if ($LASTEXITCODE -ne 0 -or -not (Test-Path $tmpFile)) { return $null }
    if ((Get-Item $tmpFile).Length -ne $len) { return $null }
    return (Get-FileHash $tmpFile -Algorithm SHA256).Hash
}

# ---------------------------------------------------------------------------
# Worker mode: download one segment's missing tail in small chunks and append.
# ---------------------------------------------------------------------------
if ($Worker) {
    try {
        $segPath = Get-SegPath $WorkDir $Index
        $chunkBytes = [long]$ChunkMB * 1MB
        $guard = 0
        while ($true) {
            $cur = 0L
            if (Test-Path $segPath) { $cur = (Get-Item $segPath).Length }
            $expected = $SegEnd - $SegStart + 1
            if ($cur -ge $expected) { break }
            $guard++
            if ($guard -gt 5000) { throw ("worker {0}: too many chunk attempts" -f $Index) }

            $want = [math]::Min($chunkBytes, $expected - $cur)
            $rStart = $SegStart + $cur
            $rEnd = $rStart + $want - 1
            $tmp = $segPath + ".chunk"
            if (Test-Path $tmp) { Remove-Item $tmp -Force }

            $ok = $false
            for ($attempt = 1; $attempt -le 8 -and -not $ok; $attempt++) {
                & curl.exe -sS -L --fail --connect-timeout 20 `
                    --speed-limit 10240 --speed-time 30 `
                    --retry 3 --retry-all-errors `
                    -r "$rStart-$rEnd" -o $tmp $Url 2>$null
                if ($LASTEXITCODE -eq 0 -and (Test-Path $tmp) -and (Get-Item $tmp).Length -eq $want) {
                    $ok = $true
                } else {
                    Start-Sleep -Seconds ([math]::Min(30, 2 * $attempt))
                }
            }
            if (-not $ok) { throw ("worker {0}: failed chunk at {1}-{2} after retries" -f $Index, $rStart, $rEnd) }

            $dst = [System.IO.File]::Open($segPath, "Append", "Write")
            $src = [System.IO.File]::OpenRead($tmp)
            try { $src.CopyTo($dst, 4194304) } finally { $src.Dispose(); $dst.Dispose() }
            Remove-Item $tmp -Force -ErrorAction SilentlyContinue

            $now = (Get-Item $segPath).Length
            if (($guard % 5) -eq 0 -or $now -ge $expected) {
                Write-Host ("seg{0:D2}: {1:N1}/{2:N1} MB" -f $Index, ($now/1MB), ($expected/1MB))
            }
        }
        # Defensive trim if a bug ever overshoots.
        $finalLen = (Get-Item $segPath).Length
        if ($finalLen -gt $expected) {
            $fs = [System.IO.File]::Open($segPath, "Open", "ReadWrite")
            try { $fs.SetLength($expected) } finally { $fs.Dispose() }
        }
        Write-Host ("seg{0:D2}: COMPLETE ({1} bytes)" -f $Index, $expected)
        exit 0
    } catch {
        Write-Host ("seg{0:D2}: WORKER ERROR: {1}" -f $Index, $_.Exception.Message)
        exit 1
    }
}

# ---------------------------------------------------------------------------
# Main mode.
# ---------------------------------------------------------------------------
if (-not $Url) { throw "-Url is required (or run a wrapper that supplies it)." }
if (-not $WorkDir) {
    if ($Output) { $WorkDir = Split-Path -Parent $Output }
    else { $WorkDir = Join-Path $env:TEMP "download-file" }
}
New-Item -ItemType Directory -Force -Path $WorkDir | Out-Null
if (-not $Output) {
    $name = ([Uri]$Url).Segments[-1]
    if (-not $name) { $name = "download.bin" }
    $Output = Join-Path $WorkDir $name
}

Write-Log "URL: $Url"
if ($Total -le 0) {
    $Total = Get-RemoteSize $Url
    Write-Log "Remote size: $Total bytes (auto-detected)"
} else {
    Write-Log "Expected size: $Total bytes"
}

# Idempotency: a complete output file means the download/assembly is done
# (segment files may have been removed afterwards to reclaim disk space).
if ((Test-Path $Output) -and (Get-Item $Output).Length -eq $Total) {
    Write-Log "Output already complete: $Output ($Total bytes)."
    if ($VerifyOnly) {
        Write-Host "output: OK ($Total bytes)"
        return
    }
    if ($ExtractZipTo -and $Output.ToLower().EndsWith(".zip")) {
        $marker = Join-Path $ExtractZipTo "source.properties"
        if (Test-Path $marker) {
            Write-Log "Extraction target already populated (source.properties present); skipping extraction."
        } else {
            Add-Type -AssemblyName System.IO.Compression.FileSystem
            $stage = Join-Path $WorkDir ("extract-" + [guid]::NewGuid().ToString("N").Substring(0, 8))
            Write-Log "Extracting ZIP to staging $stage ..."
            [System.IO.Compression.ZipFile]::ExtractToDirectory($Output, $stage)
            $top = @(Get-ChildItem $stage -Force)
            if ($top.Count -eq 1 -and $top[0].PSIsContainer) { $src = $top[0].FullName } else { $src = $stage }
            New-Item -ItemType Directory -Force -Path $ExtractZipTo | Out-Null
            Copy-Item -Path (Join-Path $src "*") -Destination $ExtractZipTo -Recurse -Force
            Remove-Item -Recurse -Force $stage
            Write-Log "Extraction complete."
        }
    }
    Write-Log "ALL DONE (already complete)."
    return
}

$manifestPath = Join-Path $WorkDir "download-manifest.json"
$manifest = [pscustomobject]@{ url = $Url; total = $Total; parts = $Parts; createdAt = (Get-Date).ToString("o") }
if (Test-Path $manifestPath) {
    $old = Get-Content $manifestPath -Raw | ConvertFrom-Json
    $same = ($old.url -eq $Url -and [long]$old.total -eq $Total -and [int]$old.parts -eq $Parts)
    if (-not $same -and -not $Force) {
        throw "Manifest mismatch in $WorkDir (old: $($old.url) total=$($old.total) parts=$($old.parts)). Use -Force to overwrite the manifest, or choose a fresh -WorkDir."
    }
    if (-not $same) {
        Write-Log "Manifest differs but -Force given; rewriting manifest."
        $manifest | ConvertTo-Json | Set-Content -Path $manifestPath -Encoding UTF8
    }
} else {
    $manifest | ConvertTo-Json | Set-Content -Path $manifestPath -Encoding UTF8
}

$ranges = Get-SegmentRanges $Total $Parts
$probeTmp = Join-Path $WorkDir "prefix-probe.bin"

# Validate existing segment files: length bounds + prefix hash vs server.
foreach ($r in $ranges) {
    $seg = Get-SegPath $WorkDir $r.Index
    if (-not (Test-Path $seg)) { continue }
    $len = (Get-Item $seg).Length
    if ($len -gt $r.Expected) {
        throw "$seg is $len bytes but segment expected max $($r.Expected). Move/delete it or re-run with a fresh WorkDir."
    }
    if ($len -ge 1MB) {
        $localHash = Get-FileHashSlice $seg 0 1048576
        $serverHash = Get-ServerSliceHash $Url $r.Start 1048576 $probeTmp
        if (-not $serverHash) {
            Write-Log "WARNING: could not verify prefix of seg-$($r.Index.ToString('D2')) (server probe failed); continuing without hash check."
        } elseif ($localHash -ne $serverHash) {
            throw "Prefix mismatch for seg-$($r.Index.ToString('D2')) vs server range $($r.Start). The file does not belong to this URL/layout. Inspect and remove it, then resume."
        } else {
            Write-Log ("seg-{0:D2}: prefix verified ({1:N1}/{2:N1} MB present)" -f $r.Index, ($len/1MB), ($r.Expected/1MB))
        }
    } else {
        Write-Log ("seg-{0:D2}: {1:N1}/{2:N1} MB present (too small to hash-probe)" -f $r.Index, ($len/1MB), ($r.Expected/1MB))
    }
}
Remove-Item $probeTmp -Force -ErrorAction SilentlyContinue

if ($VerifyOnly) {
    $ok = $true
    foreach ($r in $ranges) {
        $seg = Get-SegPath $WorkDir $r.Index
        $len = if (Test-Path $seg) { (Get-Item $seg).Length } else { 0 }
        $state = if ($len -eq $r.Expected) { "OK" } else { "INCOMPLETE" }
        if ($state -ne "OK") { $ok = $false }
        Write-Host ("seg-{0:D2}: {1}/{2} bytes  {3}" -f $r.Index, $len, $r.Expected, $state)
    }
    if (Test-Path $Output) {
        $outLen = (Get-Item $Output).Length
        Write-Host ("output: {0} bytes ({1})" -f $outLen, $(if ($outLen -eq $Total) { "OK" } else { "SIZE MISMATCH" }))
    }
    Write-Host $(if ($ok) { "ALL SEGMENTS COMPLETE" } else { "SEGMENTS MISSING DATA" })
    return
}

# Launch one worker per incomplete segment.
$exe = (Get-Process -Id $PID).Path
if (-not $exe -or -not (Test-Path $exe)) { $exe = "powershell.exe" }
$workers = @()
foreach ($r in $ranges) {
    $seg = Get-SegPath $WorkDir $r.Index
    $len = if (Test-Path $seg) { (Get-Item $seg).Length } else { 0 }
    if ($len -ge $r.Expected) {
        Write-Log ("seg-{0:D2} already complete; skipping worker" -f $r.Index)
        continue
    }
    $outLog = Join-Path $WorkDir ("worker-{0:D2}.out.log" -f $r.Index)
    $errLog = Join-Path $WorkDir ("worker-{0:D2}.err.log" -f $r.Index)
    $argString = '-NoProfile -ExecutionPolicy Bypass -File "{0}" -Worker -Index {1} -SegStart {2} -SegEnd {3} -Url "{4}" -WorkDir "{5}" -ChunkMB {6}' -f `
        $PSCommandPath, $r.Index, $r.Start, $r.End, $Url, $WorkDir, $ChunkMB
    $p = Start-Process -FilePath $exe -ArgumentList $argString -PassThru -WindowStyle Hidden `
        -RedirectStandardOutput $outLog -RedirectStandardError $errLog
    $workers += [pscustomobject]@{ Proc = $p; Range = $r; OutLog = $outLog; ErrLog = $errLog }
    Write-Log ("launched worker for seg-{0:D2} (pid {1})" -f $r.Index, $p.Id)
}

# Monitor until all workers exit.
while ($true) {
    $running = $workers | Where-Object { -not $_.Proc.HasExited }
    if (-not $running) { break }
    Start-Sleep -Seconds 10
    $totalNow = 0L
    foreach ($r in $ranges) {
        $seg = Get-SegPath $WorkDir $r.Index
        if (Test-Path $seg) { $totalNow += (Get-Item $seg).Length }
    }
    Write-Log ("progress: {0:N1}/{1:N1} MB ({2:N0}%)" -f ($totalNow/1MB), ($Total/1MB), (100.0*$totalNow/$Total))
}

# Wait for every worker process to fully exit. ExitCode is best-effort: on some
# hosts Start-Process returns a Process object whose ExitCode is $null even after
# a clean exit, so segment SIZE (checked below) is the authoritative gate.
foreach ($w in $workers) {
    try { $w.Proc.WaitForExit() } catch { }
}

# Authoritative final segment check; include the worker error tail on failure.
$failed = @()
foreach ($r in $ranges) {
    $seg = Get-SegPath $WorkDir $r.Index
    $len = if (Test-Path $seg) { (Get-Item $seg).Length } else { 0 }
    if ($len -ne $r.Expected) {
        $errTail = ""
        $w = $workers | Where-Object { $_.Range.Index -eq $r.Index } | Select-Object -First 1
        if ($w -and (Test-Path $w.ErrLog)) { $errTail = (Get-Content $w.ErrLog -Tail 20) -join "`n" }
        $failed += ("seg-{0:D2}: {1}/{2} bytes`n{3}" -f $r.Index, $len, $r.Expected, $errTail)
    }
}
if ($failed.Count -gt 0) {
    throw ("One or more segments are incomplete after workers:`n" + ($failed -join "`n---`n"))
}

# Assemble.
Write-Log "Assembling $Output ..."
$outFs = [System.IO.File]::Create($Output)
try {
    foreach ($r in $ranges) {
        $seg = Get-SegPath $WorkDir $r.Index
        $inFs = [System.IO.File]::OpenRead($seg)
        try { $inFs.CopyTo($outFs, 4194304) } finally { $inFs.Dispose() }
    }
} finally { $outFs.Dispose() }

$outLen = (Get-Item $Output).Length
if ($outLen -ne $Total) { throw "Assembled size mismatch: $outLen vs $Total" }
Write-Log "Verified output: $Output ($outLen bytes)"

# Optional ZIP extraction with single-top-level-folder lift.
if ($ExtractZipTo) {
    if (-not $Output.ToLower().EndsWith(".zip")) {
        Write-Log "ExtractZipTo set but output is not a .zip; skipping extraction."
    } else {
        Add-Type -AssemblyName System.IO.Compression.FileSystem
        $stage = Join-Path $WorkDir ("extract-" + [guid]::NewGuid().ToString("N").Substring(0,8))
        Write-Log "Extracting ZIP to staging $stage ..."
        [System.IO.Compression.ZipFile]::ExtractToDirectory($Output, $stage)
        $top = @(Get-ChildItem $stage -Force)
        if ($top.Count -eq 1 -and $top[0].PSIsContainer) { $src = $top[0].FullName } else { $src = $stage }
        New-Item -ItemType Directory -Force -Path $ExtractZipTo | Out-Null
        Write-Log "Copying contents into $ExtractZipTo ..."
        Copy-Item -Path (Join-Path $src "*") -Destination $ExtractZipTo -Recurse -Force
        Remove-Item -Recurse -Force $stage
        Write-Log "Extraction complete."
    }
}

if ($RemoveSegments) {
    foreach ($r in $ranges) {
        $seg = Get-SegPath $WorkDir $r.Index
        Remove-Item $seg -Force -ErrorAction SilentlyContinue
    }
    Write-Log "Segment files removed (-RemoveSegments)."
}

Write-Log "ALL DONE."

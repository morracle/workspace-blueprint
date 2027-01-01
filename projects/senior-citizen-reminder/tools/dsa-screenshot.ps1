# Capture the window of an app running in Desktop Subsystem for Android (DSA) to a PNG.
# Usage: .\tools\dsa-screenshot.ps1 -Title "Nseet" -Out "docs\screenshots\10-dsa-home.png" [-Full]
# Default captures only the Android content area (client rect, without the desktop title bar).
# -Full includes the desktop window frame. Uses a screen grab, so the window is brought to the front first.
param(
    [string]$Title = "Nseet",
    [Parameter(Mandatory = $true)][string]$Out,
    [switch]$Full
)
Add-Type -AssemblyName System.Drawing
Add-Type @"
using System;
using System.Runtime.InteropServices;
public static class DsaWin {
    [StructLayout(LayoutKind.Sequential)] public struct RECT { public int Left, Top, Right, Bottom; }
    [StructLayout(LayoutKind.Sequential)] public struct POINT { public int X, Y; }
    [DllImport("user32.dll")] public static extern bool GetWindowRect(IntPtr hWnd, out RECT rect);
    [DllImport("user32.dll")] public static extern bool GetClientRect(IntPtr hWnd, out RECT rect);
    [DllImport("user32.dll")] public static extern bool ClientToScreen(IntPtr hWnd, ref POINT pt);
    [DllImport("user32.dll")] public static extern bool IsWindowVisible(IntPtr hWnd);
    [DllImport("user32.dll")] public static extern bool SetForegroundWindow(IntPtr hWnd);
    [DllImport("user32.dll")] public static extern bool ShowWindow(IntPtr hWnd, int cmd);
    [DllImport("user32.dll")] public static extern bool SetProcessDPIAware();
}
"@
# Without DPI awareness GetWindowRect returns virtualised (scaled-down) coordinates and the capture is clipped.
[void][DsaWin]::SetProcessDPIAware()
$proc = Get-Process | Where-Object { $_.MainWindowHandle -ne 0 -and $_.MainWindowTitle -like "*$Title*" } | Select-Object -First 1
if (-not $proc) { Write-Error "No visible window with title like '$Title'"; exit 1 }
$h = $proc.MainWindowHandle
[void][DsaWin]::ShowWindow($h, 9)   # SW_RESTORE
[void][DsaWin]::SetForegroundWindow($h)
Start-Sleep -Milliseconds 450
if ($Full) {
    $r = New-Object DsaWin+RECT
    [void][DsaWin]::GetWindowRect($h, [ref]$r)
    $x = $r.Left; $y = $r.Top; $w = $r.Right - $r.Left; $hh = $r.Bottom - $r.Top
} else {
    $cr = New-Object DsaWin+RECT
    [void][DsaWin]::GetClientRect($h, [ref]$cr)
    $pt = New-Object DsaWin+POINT
    [void][DsaWin]::ClientToScreen($h, [ref]$pt)
    $x = $pt.X; $y = $pt.Y; $w = $cr.Right - $cr.Left; $hh = $cr.Bottom - $cr.Top
}
if ($w -le 0 -or $hh -le 0) { Write-Error "Bad window rect $w x $hh"; exit 1 }
$bmp = New-Object System.Drawing.Bitmap $w, $hh
$g = [System.Drawing.Graphics]::FromImage($bmp)
$g.CopyFromScreen($x, $y, 0, 0, (New-Object System.Drawing.Size $w, $hh))
$g.Dispose()
if ([System.IO.Path]::IsPathRooted($Out)) { $fullPath = $Out } else { $fullPath = Join-Path $PWD.ProviderPath $Out }
$fullPath = [System.IO.Path]::GetFullPath($fullPath)
New-Item -ItemType Directory -Force -Path (Split-Path $fullPath) | Out-Null
$bmp.Save($fullPath, [System.Drawing.Imaging.ImageFormat]::Png)
$bmp.Dispose()
Write-Host ("captured '{0}' ({1}) client=({2},{3}) {4}x{5} -> {6}" -f $proc.MainWindowTitle, $proc.ProcessName, $x, $y, $w, $hh, $fullPath)


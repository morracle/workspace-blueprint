# Loads the user-scope Android toolchain into the current PowerShell session.
# Usage:  . .\tools\android-env.ps1
# (New terminals already get these from the persisted user environment variables.)

$__jdk  = Join-Path $env:USERPROFILE 'tools\jdk-21'
$__sdk  = Join-Path $env:LOCALAPPDATA 'Android\Sdk'
$__grad = Join-Path $env:USERPROFILE 'tools\gradle-8.9'

$env:JAVA_HOME = $__jdk
$env:ANDROID_HOME = $__sdk
$env:ANDROID_SDK_ROOT = $__sdk

$parts = @("$__jdk\bin", "$__sdk\platform-tools", "$__sdk\cmdline-tools\latest\bin", "$__grad\bin")
$current = ($env:PATH -split ';') | Where-Object { $_ }
foreach ($p in $parts) { if ($current -notcontains $p) { $current = @($p) + $current } }
$env:PATH = $current -join ';'

Write-Host "JAVA_HOME    = $env:JAVA_HOME"
Write-Host "ANDROID_HOME = $env:ANDROID_HOME"
Write-Host "gradle       = $__grad\bin\gradle.bat"

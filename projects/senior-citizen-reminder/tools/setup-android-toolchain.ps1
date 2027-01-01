# Sets up a user-scope Android build toolchain — no admin rights needed.
#   JDK 21 (Eclipse Temurin)        -> %USERPROFILE%\tools\jdk-21
#   Gradle 8.9                      -> %USERPROFILE%\tools\gradle-8.9
#   Android SDK cmdline-tools       -> %LOCALAPPDATA%\Android\Sdk\cmdline-tools\latest
#   SDK packages                    -> platform-tools, platforms;android-35, build-tools;35.0.0
# Re-running is safe: downloads and extractions are skipped when already present.
#
# Usage:  pwsh -NoProfile -ExecutionPolicy Bypass -File setup-android-toolchain.ps1

param(
  [string]$ToolsRoot = (Join-Path $env:USERPROFILE 'tools'),
  [string]$SdkRoot = (Join-Path $env:LOCALAPPDATA 'Android\Sdk'),
  [string]$JdkUrl = 'https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13.1%2B2/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13.1_2.zip',
  [string]$JdkDirName = 'jdk-21',
  [string]$CmdlineToolsUrl = 'https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip',
  [string]$GradleUrl = 'https://services.gradle.org/distributions/gradle-8.9-bin.zip',
  [string]$GradleDirName = 'gradle-8.9',
  [string]$Platform = 'platforms;android-35',
  [string]$BuildTools = 'build-tools;35.0.0'
)

$ErrorActionPreference = 'Stop'
$ProgressPreference = 'SilentlyContinue'
$downloads = Join-Path $ToolsRoot 'downloads'
New-Item -ItemType Directory -Force -Path $downloads, $ToolsRoot, $SdkRoot | Out-Null

function Get-Zip([string]$Url, [string]$Dest) {
  if ((Test-Path $Dest) -and ((Get-Item $Dest).Length -gt 1MB)) {
    Write-Host "cached $Dest"
    return
  }
  Write-Host "downloading $Url"
  & curl.exe -L --fail --retry 3 --silent --show-error -o $Dest $Url
  if ($LASTEXITCODE -ne 0) { throw "download failed: $Url" }
  Write-Host "downloaded $([math]::Round((Get-Item $Dest).Length / 1MB, 1)) MB -> $Dest"
}

function Expand-To([string]$Zip, [string]$WorkDir, [string]$Inner, [string]$Target, [string]$Probe) {
  if (Test-Path (Join-Path $Target $Probe)) { Write-Host "already extracted: $Target"; return }
  if (Test-Path $WorkDir) { Remove-Item $WorkDir -Recurse -Force }
  Write-Host "extracting $Zip ..."
  Expand-Archive -Path $Zip -DestinationPath $WorkDir -Force
  $source = if ($Inner) { Join-Path $WorkDir $Inner } else { (Get-ChildItem $WorkDir -Directory | Select-Object -First 1).FullName }
  New-Item -ItemType Directory -Force -Path (Split-Path $Target) | Out-Null
  if (Test-Path $Target) { Remove-Item $Target -Recurse -Force }
  Move-Item $source $Target
  Write-Host "extracted -> $Target"
}

$jdkZip = Join-Path $downloads 'jdk21.zip'
$cmdZip = Join-Path $downloads 'cmdline-tools.zip'
$gradleZip = Join-Path $downloads 'gradle-8.9-bin.zip'

Get-Zip $JdkUrl $jdkZip
Get-Zip $CmdlineToolsUrl $cmdZip
Get-Zip $GradleUrl $gradleZip

$jdkHome = Join-Path $ToolsRoot $JdkDirName
$gradleHome = Join-Path $ToolsRoot $GradleDirName
$cmdLatest = Join-Path $SdkRoot 'cmdline-tools\latest'

Expand-To $jdkZip (Join-Path $downloads 'jdk-extract') '' $jdkHome 'bin\java.exe'
Expand-To $gradleZip (Join-Path $downloads 'gradle-extract') '' $gradleHome 'bin\gradle.bat'
Expand-To $cmdZip (Join-Path $downloads 'cmdline-extract') 'cmdline-tools' $cmdLatest 'bin\sdkmanager.bat'

$env:JAVA_HOME = $jdkHome
$env:ANDROID_HOME = $SdkRoot
$env:ANDROID_SDK_ROOT = $SdkRoot
$env:PATH = "$jdkHome\bin;$SdkRoot\platform-tools;$gradleHome\bin;$env:PATH"

Write-Host "java: $(& "$jdkHome\bin\java.exe" -version 2>&1 | Select-Object -First 1)"
Write-Host "gradle: $(& "$gradleHome\bin\gradle.bat" --version 2>&1 | Select-String '^Gradle ' | Select-Object -First 1)"

$sdkmanager = Join-Path $cmdLatest 'bin\sdkmanager.bat'
$yes = Join-Path $downloads 'yes.txt'
Set-Content -Path $yes -Value (@('y') * 80) -Encoding ascii

Write-Host 'accepting SDK licenses ...'
Get-Content $yes | & $sdkmanager --sdk_root="$SdkRoot" --licenses 2>&1 | Select-Object -Last 4

Write-Host "installing SDK packages ($Platform, $BuildTools, platform-tools) ..."
Get-Content $yes | & $sdkmanager --sdk_root="$SdkRoot" 'platform-tools' $Platform $BuildTools 2>&1 | Select-Object -Last 12

# Persist for new shells (user scope only).
[Environment]::SetEnvironmentVariable('JAVA_HOME', $jdkHome, 'User')
[Environment]::SetEnvironmentVariable('ANDROID_HOME', $SdkRoot, 'User')
[Environment]::SetEnvironmentVariable('ANDROID_SDK_ROOT', $SdkRoot, 'User')
$userPath = [Environment]::GetEnvironmentVariable('Path', 'User')
if ($null -eq $userPath) { $userPath = '' }
foreach ($p in @("$jdkHome\bin", "$SdkRoot\platform-tools", "$SdkRoot\cmdline-tools\latest\bin", "$gradleHome\bin")) {
  if ((($userPath -split ';') -notcontains $p)) { $userPath = ($userPath.TrimEnd(';') + ';' + $p) }
}
[Environment]::SetEnvironmentVariable('Path', $userPath, 'User')

Write-Host '--- installed ---'
if (Test-Path (Join-Path $SdkRoot 'platforms')) { Get-ChildItem (Join-Path $SdkRoot 'platforms') -Directory | ForEach-Object { "platform: $($_.Name)" } }
if (Test-Path (Join-Path $SdkRoot 'build-tools')) { Get-ChildItem (Join-Path $SdkRoot 'build-tools') -Directory | ForEach-Object { "build-tools: $($_.Name)" } }
Write-Host 'DONE toolchain setup'

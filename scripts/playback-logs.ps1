<#
.SYNOPSIS
Installs the debug build on the USB phone, opens it, and saves playback logs to this PC.

.DESCRIPTION
Play Videos on the phone while it records, then press Enter to stop.
Each run writes a new file: build\logs\playback-<date>-<time>.log (ignored by git, removed by "gradlew clean").

.PARAMETER NoInstall
Skip the build and install; use the app already on the phone.

.EXAMPLE
.\scripts\playback-logs.ps1
.EXAMPLE
.\scripts\playback-logs.ps1 -NoInstall
#>
param([switch]$NoInstall)

$ErrorActionPreference = 'Stop'
$root = Split-Path $PSScriptRoot
$adb = "$env:LOCALAPPDATA\Android\Sdk\platform-tools\adb.exe"
if (-not (Test-Path $adb)) { throw "adb not found at $adb. Install Android SDK Platform-Tools." }

# -d = the USB device only, so a running emulator is never picked by mistake.
$state = & $adb -d get-state
if ($state -ne 'device') { throw 'Phone not ready. Plug it in, turn on USB debugging, and accept the prompt on its screen.' }

if (-not $NoInstall) {
    # -p points Gradle at the project, so the script works from any folder.
    & "$root\gradlew.bat" -p $root installDebug
    if ($LASTEXITCODE -ne 0) { throw 'Build or install failed, see the Gradle output above.' }
}

$logDir = New-Item -ItemType Directory -Force "$root\build\logs"
$logFile = Join-Path $logDir "playback-$(Get-Date -Format 'yyyyMMdd-HHmmss').log"

& $adb -d logcat -c # Drop old lines, so the file holds only this run.

# logcat runs until stopped, so it gets its own process that writes straight to the file.
$logcat = Start-Process $adb -ArgumentList '-d logcat -s NetDebug EventLogger PlaybackService StreamLinkSwapper' `
    -RedirectStandardOutput $logFile -NoNewWindow -PassThru
try {
    # -S restarts the app if it is already open, so every run begins from the same state.
    & $adb -d shell am start -S -n dev.mache.player/.MainActivity
    Read-Host 'Recording. Play Videos on the phone, then press Enter to stop'
} finally {
    # Also runs on Ctrl+C, so logcat is never left running in the background.
    if (-not $logcat.HasExited) { Stop-Process -Id $logcat.Id }
}

Write-Host "Saved: $logFile"

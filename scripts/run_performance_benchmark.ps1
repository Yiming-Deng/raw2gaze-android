param(
    [string]$Serial = $env:ANDROID_SERIAL,
    [string]$ApkPath = "",
    [int]$Warmup = 3,
    [int]$Iterations = 10,
    [switch]$IncludeNnapi,
    [switch]$CandidateOnly,
    [string]$CandidateFilter = "",
    [int]$TimeoutSeconds = 600,
    [string]$OutputDir = ""
)

$ErrorActionPreference = "Stop"

$RootDir = Resolve-Path (Join-Path $PSScriptRoot "..")
Set-Location $RootDir

$Sdk = if ($env:ANDROID_HOME) { $env:ANDROID_HOME } else { Join-Path $env:LOCALAPPDATA "Android\Sdk" }
$Adb = Join-Path $Sdk "platform-tools\adb.exe"
if (-not (Test-Path $Adb)) {
    throw "adb not found: $Adb"
}

if (-not $Serial) {
    $devices = & $Adb devices | Select-String "^\S+\s+device$"
    if ($devices.Count -ne 1) {
        throw "Expected exactly one ready device or pass -Serial / ANDROID_SERIAL. Ready devices: $($devices.Count)"
    }
    $Serial = ($devices[0].ToString() -split "\s+")[0]
}

if (-not $ApkPath) {
    $ApkPath = Join-Path $RootDir "app\build\outputs\apk\debug\app-debug.apk"
}
if (-not (Test-Path $ApkPath)) {
    throw "APK not found: $ApkPath"
}

$RunId = "$(Get-Date -Format "yyyyMMdd_HHmmss_fff")_${PID}_$([System.Guid]::NewGuid().ToString("N").Substring(0, 6))"
if (-not $OutputDir) {
    $OutputDir = Join-Path $RootDir "performance-results\$RunId"
}
New-Item -ItemType Directory -Force -Path $OutputDir | Out-Null

& $Adb devices -l | Set-Content -Encoding utf8 (Join-Path $OutputDir "devices.txt")
@(
    "selected_serial=$Serial"
    "device_model=$(& $Adb -s $Serial shell getprop ro.product.model)"
    "android_version=$(& $Adb -s $Serial shell getprop ro.build.version.release)"
    "sdk=$(& $Adb -s $Serial shell getprop ro.build.version.sdk)"
    "abi=$(& $Adb -s $Serial shell getprop ro.product.cpu.abi)"
) | Set-Content -Encoding utf8 (Join-Path $OutputDir "device_info.txt")

& $Adb -s $Serial install -r $ApkPath | Set-Content -Encoding utf8 (Join-Path $OutputDir "install.txt")
& $Adb -s $Serial shell am force-stop com.raw2gaze.android 2>$null
& $Adb -s $Serial logcat -c
$StartArgs = @(
    "shell", "am", "start",
    "-n", "com.raw2gaze.android/.MainActivity",
    "--ez", "run_benchmark", "true",
    "--ei", "benchmark_warmup", "$Warmup",
    "--ei", "benchmark_iterations", "$Iterations",
    "--ez", "benchmark_include_nnapi", $([string]$IncludeNnapi.IsPresent).ToLowerInvariant(),
    "--ez", "benchmark_candidate_only", $([string]$CandidateOnly.IsPresent).ToLowerInvariant()
)
if ($CandidateFilter) {
    $StartArgs += @("--es", "benchmark_candidate_filter", $CandidateFilter)
}
& $Adb -s $Serial @StartArgs | Set-Content -Encoding utf8 (Join-Path $OutputDir "start.txt")

$Deadline = (Get-Date).AddSeconds($TimeoutSeconds)
$Logs = $null
while ((Get-Date) -lt $Deadline) {
    Start-Sleep -Seconds 3
    $Current = & $Adb -s $Serial logcat -d -s Raw2Gaze
    if ($Current | Select-String "benchmark_summary=") {
        $Logs = $Current
        break
    }
}

if (-not $Logs) {
    & $Adb -s $Serial logcat -d -s Raw2Gaze | Set-Content -Encoding utf8 (Join-Path $OutputDir "raw2gaze_timeout_logcat.txt")
    throw "Timed out waiting for benchmark_summary."
}

$Logs | Set-Content -Encoding utf8 (Join-Path $OutputDir "raw2gaze_logcat.txt")
$BenchmarkLines = $Logs | Select-String "benchmark_config=|benchmark=|benchmark_model_only_p95_fps=|benchmark_summary=" | ForEach-Object { $_.ToString() }
$BenchmarkLines | Set-Content -Encoding utf8 (Join-Path $OutputDir "benchmark.txt")

$Pass = ($BenchmarkLines -join "`n") -match "benchmark_summary=PASS"
$Status = if ($Pass) { "PASS" } else { "FAIL" }
@(
    "performance_benchmark=$Status"
    "selected_serial=$Serial"
    "evidence_dir=$OutputDir"
) | Set-Content -Encoding utf8 (Join-Path $OutputDir "summary.txt")

Get-Content (Join-Path $OutputDir "benchmark.txt")
Get-Content (Join-Path $OutputDir "summary.txt")

if (-not $Pass) {
    exit 1
}

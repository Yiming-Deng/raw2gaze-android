param(
    [string]$Serial = $env:ANDROID_SERIAL,
    [string]$ApkPath = "",
    [string]$CandidateFilter = "finetune_v1_static_int8_real",
    [int]$Frames = 120,
    [switch]$CenterCropOnly,
    [switch]$FullFrame,
    [switch]$FullEfe,
    [string]$FullEfeModel = "default",
    [int]$DetectionInterval = 1,
    [int]$IntraOpThreads = 4,
    [int]$TimeoutSeconds = 60,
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
& $Adb -s $Serial shell pm grant com.raw2gaze.android android.permission.CAMERA 2>$null
& $Adb -s $Serial shell am force-stop com.raw2gaze.android 2>$null
& $Adb -s $Serial logcat -c
$StartArgs = @(
    "shell", "am", "start",
    "-n", "com.raw2gaze.android/.MainActivity",
    "--ez", "run_live_benchmark", "true",
    "--es", "live_benchmark_candidate_filter", $CandidateFilter,
    "--ei", "live_benchmark_frames", "$Frames",
    "--el", "live_benchmark_timeout_ms", "$($TimeoutSeconds * 1000)",
    "--ei", "live_benchmark_detection_interval", "$DetectionInterval",
    "--ei", "live_benchmark_intra_op_threads", "$IntraOpThreads",
    "--ez", "live_benchmark_full_frame", $([string]$FullFrame.IsPresent).ToLowerInvariant(),
    "--ez", "live_benchmark_full_efe", $([string]$FullEfe.IsPresent).ToLowerInvariant(),
    "--es", "live_benchmark_full_efe_model", $FullEfeModel,
    "--ez", "live_benchmark_use_face_detector", $([string](-not $CenterCropOnly.IsPresent)).ToLowerInvariant()
)
& $Adb -s $Serial @StartArgs | Set-Content -Encoding utf8 (Join-Path $OutputDir "start.txt")

$Deadline = (Get-Date).AddSeconds($TimeoutSeconds + 10)
$Logs = $null
while ((Get-Date) -lt $Deadline) {
    Start-Sleep -Seconds 3
    $Current = & $Adb -s $Serial logcat -d -s Raw2Gaze
    if ($Current | Select-String "live_benchmark_summary=") {
        $Logs = $Current
        break
    }
}

if (-not $Logs) {
    & $Adb -s $Serial logcat -d -s Raw2Gaze | Set-Content -Encoding utf8 (Join-Path $OutputDir "raw2gaze_timeout_logcat.txt")
    throw "Timed out waiting for live_benchmark_summary."
}

$Logs | Set-Content -Encoding utf8 (Join-Path $OutputDir "raw2gaze_logcat.txt")
$BenchmarkLines = $Logs | Select-String "live_benchmark_config=|live_benchmark_processed_frames=|live_benchmark=|live_benchmark_p95_fps=|live_benchmark_summary=" | ForEach-Object { $_.ToString() }
$BenchmarkLines | Set-Content -Encoding utf8 (Join-Path $OutputDir "benchmark.txt")

$Pass = ($BenchmarkLines -join "`n") -match "live_benchmark_summary=PASS"
$Status = if ($Pass) { "PASS" } else { "FAIL" }
@(
    "live_pipeline_benchmark=$Status"
    "selected_serial=$Serial"
    "candidate_filter=$CandidateFilter"
    "frames=$Frames"
    "center_crop_only=$($CenterCropOnly.IsPresent)"
    "full_frame=$($FullFrame.IsPresent)"
    "full_efe=$($FullEfe.IsPresent)"
    "full_efe_model=$FullEfeModel"
    "detection_interval=$DetectionInterval"
    "intra_op_threads=$IntraOpThreads"
    "evidence_dir=$OutputDir"
) | Set-Content -Encoding utf8 (Join-Path $OutputDir "summary.txt")

Get-Content (Join-Path $OutputDir "benchmark.txt")
Get-Content (Join-Path $OutputDir "summary.txt")

if (-not $Pass) {
    exit 1
}

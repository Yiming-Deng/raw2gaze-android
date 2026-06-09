param(
    [string]$BusId = "",
    [switch]$Install
)

Set-StrictMode -Version Latest
$ErrorActionPreference = "Stop"

function Find-Usbipd {
    $command = Get-Command usbipd -ErrorAction SilentlyContinue
    if ($null -ne $command) {
        return $command.Source
    }

    $candidates = @()
    if (-not [string]::IsNullOrWhiteSpace($env:ProgramFiles)) {
        $candidates += Join-Path $env:ProgramFiles "usbipd-win\usbipd.exe"
    }

    $programFilesX86 = [Environment]::GetEnvironmentVariable("ProgramFiles(x86)")
    if (-not [string]::IsNullOrWhiteSpace($programFilesX86)) {
        $candidates += Join-Path $programFilesX86 "usbipd-win\usbipd.exe"
    }

    $candidates += Join-Path $env:SystemRoot "System32\usbipd.exe"

    foreach ($candidate in $candidates) {
        if (Test-Path -LiteralPath $candidate) {
            return $candidate
        }
    }

    return $null
}

function Resolve-Usbipd {
    $path = Find-Usbipd
    if ($null -ne $path) {
        return $path
    }

    if (-not $Install) {
        Write-Host "usbipd is not installed or is not on PATH."
        Write-Host "Install it with:"
        Write-Host "  winget install --interactive --exact dorssel.usbipd-win"
        Write-Host ""
        Write-Host "Or rerun this helper with:"
        Write-Host "  powershell -ExecutionPolicy Bypass -File scripts/setup_wsl_usbipd.ps1 -Install"
        exit 2
    }

    winget install --interactive --exact dorssel.usbipd-win

    $path = Find-Usbipd
    if ($null -eq $path) {
        Write-Host "usbipd was not found after installation. Open a new PowerShell window and rerun this script."
        exit 2
    }

    return $path
}

$usbipd = Resolve-Usbipd
Write-Host "usbipd_path=$usbipd"
Write-Host ""
Write-Host "Current USB devices:"
& $usbipd list

if ([string]::IsNullOrWhiteSpace($BusId)) {
    Write-Host ""
    Write-Host "Pick the Android phone BUSID from the list above, then run:"
    Write-Host "  powershell -ExecutionPolicy Bypass -File scripts/setup_wsl_usbipd.ps1 -BusId <BUSID>"
    Write-Host ""
    Write-Host "If bind fails with an access error, rerun the same command from an Administrator PowerShell."
    exit 0
}

Write-Host ""
Write-Host "Binding USB device $BusId for WSL access..."
try {
    & $usbipd bind --busid $BusId
}
catch {
    Write-Host "usbipd bind failed. If this is an access error, run this script from an Administrator PowerShell."
    throw
}

Write-Host ""
Write-Host "Attaching USB device $BusId to WSL..."
& $usbipd attach --wsl --busid $BusId

Write-Host ""
Write-Host "Done. Return to WSL and run:"
Write-Host "  scripts/diagnose_android_host.sh"
Write-Host "  scripts/check_device_ready.sh"

#Requires -Version 5.1
<#
.SYNOPSIS
    Builds the TollTrack Windows installer (EXE) using Maven + jpackage.

.DESCRIPTION
    Produces dist\TollTrack-Setup-<version>.exe (and copies to dist\TollTrack-Setup.exe).

    What it does:
      1) Runs Maven to build the app JAR and copy runtime dependencies.
      2) Stages the JAR + runtime deps into build\installer-input.
      3) Runs jpackage to create a Windows installer (.exe) with the TollTrack icon.

    Prerequisites:
      - JDK 17+ with jpackage on PATH (or JAVA_HOME set)
      - Maven (mvn) on PATH
      - WiX Toolset installed and on PATH (required by jpackage for --type exe on Windows)
        * WiX 3.x (candle/light) or a WiX version supported by your jpackage

    Notes:
      - The packaged app stores CSV data in a "data" folder next to the app working dir by default,
        or use the TOLLTRACK_DATA_DIR environment variable to override.
      - First run bootstraps default data (admin / 123456789123) when no users exist.

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\build-installer.ps1

.EXAMPLE
    powershell -ExecutionPolicy Bypass -File .\build-installer.ps1 -VerboseOutput
#>
[CmdletBinding()]
param(
    [switch]$SkipBuild,
    [switch]$VerboseOutput
)

$ErrorActionPreference = 'Stop'

$root = Split-Path -Parent $MyInvocation.MyCommand.Path
$appName    = 'TollTrack'
$appVersion = '1.0.0'
$jarName    = "tolltrack-$appVersion.jar"
$mainClass  = 'com.tolltrack.app.Launcher'   # Launcher (not JavaFX Application subclass) for reliable packaging
$vendor     = 'TollTrack'
$description = 'TollTrack toll management application'
$iconPath   = Join-Path $root 'packaging\tolltrack.ico'

function Fail([string]$Message) {
    Write-Host ""
    Write-Host "ERROR: $Message" -ForegroundColor Red
    exit 1
}

function Resolve-Tool([string]$Name, [string[]]$ExtraCandidates, [string]$Hint) {
    $cmd = Get-Command $Name -ErrorAction SilentlyContinue
    if ($cmd) { return $cmd.Source }
    foreach ($c in $ExtraCandidates) {
        if ($c -and (Test-Path $c)) { return $c }
    }
    Fail "$Name was not found. $Hint"
}

Push-Location $root
try {
    Write-Host "=== $appName installer build ===" -ForegroundColor Cyan
    Write-Host "Root: $root"

    # --- Resolve tools ---
    $jpackage = Resolve-Tool 'jpackage' @(
        $(if ($env:JAVA_HOME) { Join-Path $env:JAVA_HOME 'bin\jpackage.exe' }),
        'C:\Program Files\Java\jdk-26.0.2.1\bin\jpackage.exe',
        'C:\Program Files\Java\jdk-21\bin\jpackage.exe',
        'C:\Program Files\Java\jdk-17\bin\jpackage.exe'
    ) 'Install a JDK (17+) and add its bin folder to PATH (or set JAVA_HOME).'

    $mvn = Resolve-Tool 'mvn' @(
        'C:\Users\rhish\Downloads\netbeans-31-bin\netbeans\java\maven\bin\mvn.cmd',
        'C:\Program Files\NetBeans-*\netbeans\java\maven\bin\mvn.cmd'
    ) 'Install Maven and add it to PATH.'

    Write-Host "jpackage: $jpackage"
    Write-Host "maven:    $mvn"

    # WiX check (jpackage --type exe needs WiX on Windows). We warn clearly but let jpackage report too.
    $hasCandle = [bool](Get-Command 'candle' -ErrorAction SilentlyContinue)
    $hasLight  = [bool](Get-Command 'light'  -ErrorAction SilentlyContinue)
    $hasWix    = [bool](Get-Command 'wix'    -ErrorAction SilentlyContinue)
    if (-not ($hasCandle -and $hasLight) -and -not $hasWix) {
        Write-Host "WARNING: WiX tools not detected on PATH (candle/light or wix). jpackage --type exe may fail." -ForegroundColor Yellow
        Write-Host "         Install WiX Toolset and ensure it is on PATH. (WiX 3.x provides candle/light.)" -ForegroundColor Yellow
    } else {
        if ($hasWix) { Write-Host "WiX: $((& wix --version 2>&1 | Out-String).Trim())" }
        if ($hasCandle) { Write-Host "WiX candle: $((Get-Command candle).Source)" }
    }

    if (-not (Test-Path $iconPath)) { Fail "Icon not found: $iconPath" }

    # --- Build ---
    $jarPath = Join-Path $root "target\$jarName"
    if (-not $SkipBuild) {
        Write-Host ""
        Write-Host "Building with Maven..." -ForegroundColor Cyan
        & $mvn -DskipTests clean package dependency:copy-dependencies "-DincludeScope=runtime" "-DoutputDirectory=target/libs"
        if ($LASTEXITCODE -ne 0) { Fail "Maven build failed (exit $LASTEXITCODE)." }
    } else {
        Write-Host "Skipping Maven build (-SkipBuild)." -ForegroundColor Yellow
    }

    if (-not (Test-Path $jarPath)) { Fail "Expected JAR not found: $jarPath" }
    $libsDir = Join-Path $root 'target\libs'
    if (-not (Test-Path $libsDir)) { Fail "Missing runtime deps folder: $libsDir (run without -SkipBuild)." }

    # --- Stage installer input (JAR + runtime deps only) ---
    $inputDir = Join-Path $root 'build\installer-input'
    if (Test-Path $inputDir) { Remove-Item -Recurse -Force $inputDir }
    New-Item -ItemType Directory -Force -Path $inputDir | Out-Null

    Copy-Item $jarPath (Join-Path $inputDir $jarName) -Force
    Copy-Item (Join-Path $libsDir '*.jar') $inputDir -Force

    $staged = @(Get-ChildItem $inputDir -File -Filter '*.jar')
    if ($staged.Count -lt 2) { Fail "Staged input looks incomplete (found $($staged.Count) jars). Runtime deps are required." }
    Write-Host "Staged $($staged.Count) jars into $inputDir"

    # --- jpackage ---
    $installerDir = Join-Path $root 'build\installer'
    if (Test-Path $installerDir) { Remove-Item -Recurse -Force $installerDir }
    New-Item -ItemType Directory -Force -Path $installerDir | Out-Null

    $jpackageArgs = @(
        '--type', 'exe',
        '--name', $appName,
        '--app-version', $appVersion,
        '--vendor', $vendor,
        '--description', $description,
        '--input', $inputDir,
        '--main-jar', $jarName,
        '--main-class', $mainClass,
        '--dest', $installerDir,
        '--install-dir', $appName,
        '--win-per-user-install',
        '--win-menu',
        '--win-menu-group', $appName,
        '--win-shortcut',
        '--win-dir-chooser',
        '--icon', $iconPath,
        '--java-options', '-Dfile.encoding=UTF-8'
    )
    if ($VerboseOutput) { $jpackageArgs += '--verbose' }

    Write-Host ""
    Write-Host "Running jpackage..." -ForegroundColor Cyan
    & $jpackage @jpackageArgs
    if ($LASTEXITCODE -ne 0) { Fail "jpackage failed (exit $LASTEXITCODE). Ensure WiX Toolset is installed and on PATH." }

    $built = Get-ChildItem $installerDir -Filter "$appName-*.exe" -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1
    if (-not $built) { $built = Get-ChildItem $installerDir -Filter '*.exe' -File | Sort-Object LastWriteTime -Descending | Select-Object -First 1 }
    if (-not $built) { Fail "jpackage did not produce an installer in $installerDir" }

    $distDir = Join-Path $root 'dist'
    New-Item -ItemType Directory -Force -Path $distDir | Out-Null
    $versioned = Join-Path $distDir ("$appName-Setup-$appVersion.exe")
    $stable    = Join-Path $distDir ("$appName-Setup.exe")
    Copy-Item $built.FullName $versioned -Force
    Copy-Item $built.FullName $stable -Force

    $hash = (Get-FileHash $versioned -Algorithm SHA256).Hash
    $sizeMB = [math]::Round((Get-Item $versioned).Length / 1MB, 2)

    Write-Host ""
    Write-Host "Installer built successfully." -ForegroundColor Green
    Write-Host "  File:   $versioned"
    Write-Host "  Copy:   $stable"
    Write-Host "  Size:   $sizeMB MB"
    Write-Host "  SHA256: $hash"
}
finally {
    Pop-Location
}

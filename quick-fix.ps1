# Quick Fix Script for Android Studio Run Button
# Run this if Run button is disabled

Write-Host "Voice Recording App - Quick Fix Script" -ForegroundColor Cyan
Write-Host ""

# Check if we're in the right directory
if (-not (Test-Path "app/build.gradle.kts")) {
    Write-Host "ERROR: Not in project root directory!" -ForegroundColor Red
    Write-Host "Please run this script from: D:\twinmind" -ForegroundColor Yellow
    exit 1
}

Write-Host "Step 1: Stopping Gradle Daemon..." -ForegroundColor Yellow
if (Test-Path "gradlew") {
    bash -c "./gradlew --stop" 2>$null
    Write-Host "  Gradle daemon stopped" -ForegroundColor Green
} else {
    Write-Host "  gradlew not found, skipping" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "Step 2: Cleaning build directories..." -ForegroundColor Yellow
if (Test-Path ".gradle") {
    Remove-Item -Recurse -Force ".gradle" -ErrorAction SilentlyContinue
    Write-Host "  Removed .gradle folder" -ForegroundColor Green
}
if (Test-Path "app/build") {
    Remove-Item -Recurse -Force "app/build" -ErrorAction SilentlyContinue
    Write-Host "  Removed app/build folder" -ForegroundColor Green
}
if (Test-Path "build") {
    Remove-Item -Recurse -Force "build" -ErrorAction SilentlyContinue
    Write-Host "  Removed build folder" -ForegroundColor Green
}

Write-Host ""
Write-Host "Step 3: Checking configuration files..." -ForegroundColor Yellow
$configOk = $true

if (-not (Test-Path "build.gradle.kts")) {
    Write-Host "  ERROR: build.gradle.kts missing!" -ForegroundColor Red
    $configOk = $false
} else {
    Write-Host "  build.gradle.kts found" -ForegroundColor Green
}

if (-not (Test-Path "settings.gradle.kts")) {
    Write-Host "  ERROR: settings.gradle.kts missing!" -ForegroundColor Red
    $configOk = $false
} else {
    Write-Host "  settings.gradle.kts found" -ForegroundColor Green
}

if (-not (Test-Path "app/build.gradle.kts")) {
    Write-Host "  ERROR: app/build.gradle.kts missing!" -ForegroundColor Red
    $configOk = $false
} else {
    Write-Host "  app/build.gradle.kts found" -ForegroundColor Green
}

if (-not (Test-Path "gradle/wrapper/gradle-wrapper.properties")) {
    Write-Host "  ERROR: gradle-wrapper.properties missing!" -ForegroundColor Red
    $configOk = $false
} else {
    Write-Host "  gradle-wrapper.properties found" -ForegroundColor Green
}

Write-Host ""
if ($configOk) {
    Write-Host "Configuration files OK!" -ForegroundColor Green
} else {
    Write-Host "Configuration files MISSING! Project may be corrupted." -ForegroundColor Red
    exit 1
}

Write-Host ""
Write-Host "Step 4: Verifying SDK versions..." -ForegroundColor Yellow
$buildGradle = Get-Content "app/build.gradle.kts" -Raw
if ($buildGradle -match "compileSdk = 34") {
    Write-Host "  compileSdk = 34 (correct)" -ForegroundColor Green
} else {
    Write-Host "  WARNING: compileSdk might not be 34" -ForegroundColor Yellow
}
if ($buildGradle -match "targetSdk = 34") {
    Write-Host "  targetSdk = 34 (correct)" -ForegroundColor Green
} else {
    Write-Host "  WARNING: targetSdk might not be 34" -ForegroundColor Yellow
}

Write-Host ""
Write-Host "========================================" -ForegroundColor Cyan
Write-Host "CLEANUP COMPLETE!" -ForegroundColor Green
Write-Host "========================================" -ForegroundColor Cyan
Write-Host ""
Write-Host "Next steps in Android Studio:" -ForegroundColor Yellow
Write-Host "1. File → Invalidate Caches → Invalidate and Restart" -ForegroundColor White
Write-Host "2. Wait for Android Studio to restart" -ForegroundColor White
Write-Host "3. Click Sync button (elephant icon) or File → Sync Project" -ForegroundColor White
Write-Host "4. Wait for 'BUILD SUCCESSFUL' message" -ForegroundColor White
Write-Host "5. Run button should now be enabled!" -ForegroundColor White
Write-Host ""
Write-Host "If still having issues, see: FIX_RUN_BUTTON.md" -ForegroundColor Cyan
Write-Host ""

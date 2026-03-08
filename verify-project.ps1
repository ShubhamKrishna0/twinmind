# Project Verification Script
Write-Host "Verifying Voice Recording App Project..." -ForegroundColor Cyan
Write-Host ""

$allGood = $true
$missingFiles = @()

# Critical files to check
$criticalFiles = @(
    "build.gradle.kts",
    "app/build.gradle.kts",
    "app/src/main/AndroidManifest.xml",
    "app/src/main/java/com/voicerecording/app/VoiceRecordingApplication.kt",
    "app/src/main/java/com/voicerecording/app/data/local/AppDatabase.kt",
    "app/src/main/java/com/voicerecording/app/presentation/MainActivity.kt",
    "app/src/main/java/com/voicerecording/app/presentation/navigation/NavGraph.kt",
    "app/src/main/java/com/voicerecording/app/presentation/dashboard/DashboardScreen.kt",
    "app/src/main/java/com/voicerecording/app/presentation/meeting/PostMeetingScreen.kt",
    "app/src/main/java/com/voicerecording/app/service/RecordingService.kt",
    "app/src/main/java/com/voicerecording/app/di/AppModule.kt"
)

Write-Host "Checking critical files..." -ForegroundColor Yellow

foreach ($file in $criticalFiles) {
    if (Test-Path $file) {
        Write-Host "  OK: $file" -ForegroundColor Green
    } else {
        Write-Host "  MISSING: $file" -ForegroundColor Red
        $missingFiles += $file
        $allGood = $false
    }
}

Write-Host ""

if ($allGood) {
    Write-Host "PROJECT VERIFICATION PASSED!" -ForegroundColor Green
    Write-Host ""
    Write-Host "All critical files are in place." -ForegroundColor Green
    Write-Host "Your project is ready for end-to-end testing!" -ForegroundColor Green
    Write-Host ""
    Write-Host "Next steps:" -ForegroundColor Cyan
    Write-Host "  1. Open project in Android Studio"
    Write-Host "  2. Wait for Gradle sync"
    Write-Host "  3. Click Run button"
    Write-Host "  4. Follow END_TO_END_TESTING_GUIDE.md"
} else {
    Write-Host "PROJECT VERIFICATION FAILED!" -ForegroundColor Red
    Write-Host ""
    Write-Host "Missing files:" -ForegroundColor Red
    foreach ($file in $missingFiles) {
        Write-Host "  - $file"
    }
}

Write-Host ""

# TwinMind Style Voice Recording App (Take-Home Assignment)

Android app for robust voice recording, automatic transcription, and structured summary generation.

## Assignment Overview
- Timeline: 48 hours
- Stack: Kotlin, Jetpack Compose, MVVM, Coroutines + Flow
- Min SDK: API 24
- Goal: Replicate TwinMind-style UX and implement 3 core features:
1. Robust audio recording
2. Transcription generation
3. Structured summary generation

## Implemented Features

### 1. Record Audio (Robust)
- Foreground `RecordingService` with persistent notification.
- 30-second chunking with ~2-second overlap.
- Chunks saved locally and persisted in Room.
- Stop/Resume actions from notification.
- Dashboard meeting list updates from Room (single source of truth).

#### Edge Cases Implemented
- Phone calls:
  - Pause on incoming/outgoing call.
  - Status shown: `Paused - Phone call`.
  - Resume on call end.
- Audio focus loss:
  - Pause when focus is lost.
  - Status shown: `Paused - Audio focus lost`.
  - Resume on focus gain.
- Microphone source changes:
  - Wired/Bluetooth source changes detected.
  - Recording continues.
  - Notification shown for source change.
- Low storage:
  - Storage check before start.
  - Recording stops gracefully when space becomes insufficient.
  - Notification shown: `Recording stopped - Low storage`.
- Process death / task removal recovery:
  - Session state persisted in Room.
  - Recovery worker enqueued to continue unfinished processing.
- Silent audio detection:
  - If silence persists for 10s, warning shown:
  - `No audio detected - Check microphone`.

### 2. Generate Transcript
- Chunk-by-chunk transcription pipeline.
- Real OpenAI Whisper integration enabled when `OPENAI_API_KEY` is configured.
- Mock fallback when key is absent.
- Transcript stored in Room in chunk sequence order.
- Retry policy supports re-transcribing all chunks for a meeting on failure.
- Chunk loss avoided by DB-first persistence and recovery worker.

### 3. Generate Summary
- Transcript sent to LLM with structured JSON schema.
- 4 structured sections stored and rendered:
  - Title
  - Summary
  - Action Items
  - Key Points
- Summary updates incrementally in UI during generation.
- Loading state shown: `Generating summary...`.
- Specific error message shown with Retry action.
- Summary generation survives app kill using WorkManager worker.

## Architecture
- MVVM: `ViewModel -> Repository -> DAO/API`
- Hilt: dependency injection
- Room: local database + source of truth
- Retrofit/OkHttp: API integration
- WorkManager: resilient background processing
- Coroutines + Flow: async/reactive data flow
- 100% Jetpack Compose UI

## UI/UX
- TwinMind-inspired Dashboard and Post-Meeting screen.
- Responsive Compose layout.
- Drawer-style side menu, gradient hero, bottom capture CTA.
- Meeting detail tabs: `Questions`, `Notes`, `Transcript`.
- Detailed summary section styling and structured output.

## Project Structure
```text
app/src/main/java/com/voicerecording/app/
  data/
    local/dao
    local/entity
    remote/api
    remote/model
    repository
    mapper
  domain/
    model
    repository
  presentation/
    dashboard
    meeting
    navigation
    model
    mapper
    theme
  service/
  worker/
  di/
```

## Setup

### 1. Prerequisites
- Android Studio (latest stable)
- JDK 17
- Android SDK configured

### 2. API Key
In `local.properties`:
```properties
OPENAI_API_KEY=your_openai_key_here
```

### 3. Build
Windows:
```powershell
.\gradlew.bat clean :app:assembleDebug
```

Linux/macOS:
```bash
./gradlew clean :app:assembleDebug
```

Output APK:
- `app/build/outputs/apk/debug/app-debug.apk`

## End-to-End Flow
1. Launch app and grant permissions.
2. Tap `Capture Notes`.
3. Record and stop.
4. Chunks are saved and transcribed automatically.
5. Open note in dashboard; transcript appears.
6. Generate summary (or retry if needed).
7. View Title/Summary/Action Items/Key Points.

## Submission Checklist
- [ ] Android APK (Debug build)
- [ ] Public GitHub repository link
- [ ] Screen recording demonstrating full app flow

## Notes
- If OpenAI key is missing/invalid, transcription and summary can fall back to mock behavior.
- For security, never commit real API keys to git.

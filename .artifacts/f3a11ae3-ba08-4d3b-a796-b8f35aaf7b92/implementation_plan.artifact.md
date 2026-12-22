# Implementation Plan - Security History and Report Generation

Implement Security History (Room database stored in `noBackupFilesDir` to exclude from cloud backup, with save scan, view history list, open details, delete one, delete all with confirmation) and Report Generation (PDF export using `PdfDocument` and `ACTION_CREATE_DOCUMENT` with multi-page handling).

## User Review Required

> [!IMPORTANT]
> - **Room & KSP**: Adding Room 2.6.1 (`room-runtime`, `room-ktx`, `room-compiler`) and KSP plugin `2.2.10-1.0.29` (compatible with Kotlin 2.2.10).
> - **Cloud Backup Exclusion**: Room database is stored in `context.noBackupFilesDir` to guarantee exclusion from Android cloud backup.
> - **Privacy**: Passwords, password hashes, and checked URLs are never stored in history.
> - **PDF Export**: Uses Android's `PdfDocument` and `ACTION_CREATE_DOCUMENT` (no storage permissions required) with pagination to handle long text and multiple pages cleanly.

## Proposed Changes

### 1. Build & Gradle Files
- **`build.gradle.kts` (root)**: Add KSP plugin alias/version.
- **`app/build.gradle.kts`**: Apply KSP plugin, add Room dependencies (`room-runtime`, `room-ktx`, `room-compiler`).
- **`gradle/libs.versions.toml`**: Add Room and KSP versions and libraries.

### 2. Security History & Report Feature (`com.aegis.mobile.feature.history`)

#### [NEW] [SecurityHistoryEntity.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/data/SecurityHistoryEntity.kt)
- Room entity storing scan ID, timestamp, score, rating, coverage percentage, scoring rules version ("AEGIS-v1.0"), findings JSON/string, and recommendations.

#### [NEW] [SecurityHistoryDao.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/data/SecurityHistoryDao.kt)
- Room DAO for inserting, querying (newest first), deleting single record, and clearing all history.

#### [NEW] [SecurityHistoryDatabase.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/data/SecurityHistoryDatabase.kt)
- Room database builder pointing to `noBackupFilesDir`.

#### [NEW] [PdfExporter.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/domain/PdfExporter.kt)
- Generates a professional multi-page security report PDF using `PdfDocument` including device model, Android version, scan date, score, coverage, findings with evidence type (verified/heuristic/unavailable), recommendations, and limitations.

#### [NEW] [SecurityHistoryViewModel.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/presentation/SecurityHistoryViewModel.kt)
- Manages saving current scan, loading history records, deleting records, and exporting PDF.

#### [NEW] [SecurityHistoryScreen.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/main/java/com/aegis/mobile/feature/history/ui/SecurityHistoryScreen.kt)
- History list screen (newest first), detail view, delete confirmation dialog, and export PDF action button.

#### [NEW] [SecurityHistoryTest.kt](file:///C:/Users/vasista/AndroidStudioProjects/MyApplication/app/src/test/java/com/aegis/mobile/feature/history/SecurityHistoryTest.kt)
- Unit tests for saving, reading, and deleting history records.

### 3. Dashboard & Risk Engine Integration
- **`RiskEngineScreen.kt`**: Add "Save Scan" button to persist current risk report into Room history.
- **`DashboardScreen.kt` & `MainActivity.kt`**: Wire history screen route and navigation.

## Verification Plan

### Automated Tests
- Run unit tests: `app:testDebugUnitTest`.
- Run build: `app:assembleDebug`.

### Manual Verification
- Deploy to test phone (iQOO Z10x, Android 16 API 36).
- Run a risk assessment, save the scan, view history, delete record / delete all, and export scan report as PDF.

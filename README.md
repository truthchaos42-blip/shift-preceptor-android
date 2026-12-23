# Shift Preceptor Android

[![Android CI](https://github.com/truthchaos42-blip/shift-preceptor-android/actions/workflows/ci.yml/badge.svg)](https://github.com/truthchaos42-blip/shift-preceptor-android/actions/workflows/ci.yml)

Offline-first Android Jetpack Compose lab (`com.traos.shiftpreceptor`, `minSdk 26` / `targetSdk 37`) for clinical SBAR handoff coaching with deterministic PHI screening and strict rubric scoring.

## Key Components

- **Deterministic PHI Guard (`data/ZeroPhiGuard.kt`)** — Local pre-submission screening that blocks SBAR grading when potential PHI patterns are detected.
- **Strict Rubric Engine (`data/PreceptorRubricEngine.kt`, `model/PreceptorModels.kt`)** — Structured JSON scorecard evaluation for SBAR practice attempts.
- **Scenario Catalog (`data/SyntheticScenarioCatalog.kt`)** — Built-in synthetic training scenarios with zero real patient data.
- **On-Device AI Integration** — Configured with `com.google.firebase:firebase-ai-ondevice` and `firebase-ai` for optional local model coaching.
- **Jetpack Compose UI (`ui/ShiftPreceptorScreen.kt`, `ui/PreceptorViewModel.kt`)** — Practice editor, PHI check indicator, rubric scorecard, and attempt history.

## Build & Unit Tests

Create a local `local.properties` (gitignored) pointing to your Android SDK:

```properties
sdk.dir=C\:\\Users\\<user>\\AppData\\Local\\Android\\Sdk
```

Run unit tests (`7/7` passing) and assemble the debug APK:

```powershell
.\gradlew.bat testDebugUnitTest assembleDebug --console=plain
```

*Build outputs are written to `%USERPROFILE%\.gradle-builds\shift-preceptor-android\`.*

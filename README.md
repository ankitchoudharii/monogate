# MonoGate

A minimalist, adaptive monochrome Android app blocker that gates distracting apps behind quick mental-math challenges (`+`, `−`, `×`, `÷`). Solve a problem to unlock **10 minutes** of access.

## Features

- **Distraction App Picker**: Choose any installed app to gate, search instantaneously, and filter between all apps, gated apps, and currently unlocked apps.
- **Instant Auto-Check Math Pop-Up**: Intercepts gated apps as they open with a floating monochrome keypad overlay (`+`, `−`, `×`, `÷`). Recognizes the correct answer automatically as soon as you enter it — no need to tap submit.
- **5 Difficulty Levels & Auto-Refresh**: Choose from `Light`, `Simple`, `Focus`, `Hard`, and `Extreme` (two-step mental math). Unsolved questions automatically refresh when the countdown runs out.
- **Floating Session Timer**: Displays a sleek, draggable monochrome countdown pill over unlocked apps with tap-to-lock early control.
- **10-Minute Timed Unlock**: Solving the challenge grants a 10-minute access window (configurable from 5 to 30 minutes in Settings). When time runs out, the gate returns automatically.
- **Adaptive Monochrome UI**: Pure pitch-black AMOLED dark mode, warm e-ink paper light mode, tabular monospace timers, and optional grayscale app icons.
- **Sideload-Friendly Detection**: Uses **Usage Access** + **Display Over Other Apps** so sideloaded GitHub APKs work cleanly without hitting Android 13+ Accessibility restricted-settings blocks.

## Download APK

Pre-built APKs are compiled automatically by GitHub Actions:
- Download the ready-to-install APK from the **Releases** section (`MonoGate-latest.apk` or tagged release `MonoGate-v1.0.0.apk`).
- Or download build artifacts from the **Actions** tab.

## First-Time Android Setup

1. Install the downloaded `.apk` on your Android device (Android 8.0+).
2. Open **MonoGate** and grant **Usage Access** and **Display Over Other Apps** (plus **Notifications** on Android 13+).
3. Toggle the apps you consider distracting (e.g., Instagram, YouTube, Reddit).
4. Open a gated app — solve the math challenge to unlock it for 10 minutes!

## Local / CI Architecture

- **Kotlin 2.1 + Jetpack Compose (Material 3)** with adaptive monochrome palette tokens (`DarkMonoPalette` / `LightMonoPalette`).
- **`domain/`**: Pure unit-tested math generator (`MathProblemGenerator`), unlock window tracker (`UnlockTracker`), and foreground gating state machine (`GateDecisionEngine`).
- **`service/`**: Battery-aware foreground monitor (`AppMonitorService`) pausing completely when the screen is off or locked, plus boot restoration (`BootCompletedReceiver`).
- **`ui/`**: `MainActivity` (`HomeScreen`, `SettingsSheet`) and `MathGateActivity` (`MathGateScreen`, `MonochromeKeypad`).

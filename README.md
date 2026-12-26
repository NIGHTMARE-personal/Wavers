<div align="center">

<img src="docs/screenshots/banner.jpg" alt="Wavers Hero Banner" width="100%" />

# WAVERS

### Universal Bluetooth Earbud Companion, Real-Time Android DSP & Gemini Live Translate

[![Platform](https://img.shields.io/badge/Android-API_24–37-0F0E0D?style=for-the-badge&logo=android&logoColor=DFB86C)](https://developer.android.com/)
[![Language](https://img.shields.io/badge/Kotlin-2.4-0F0E0D?style=for-the-badge&logo=kotlin&logoColor=DFB86C)](https://kotlinlang.org/)
[![UI](https://img.shields.io/badge/Jetpack_Compose-Material_3-0F0E0D?style=for-the-badge&logo=jetpackcompose&logoColor=DFB86C)](https://developer.android.com/compose)
[![AI](https://img.shields.io/badge/Firebase_AI_Logic-Live_Translate-0F0E0D?style=for-the-badge&logo=firebase&logoColor=DFB86C)](https://firebase.google.com/docs/ai-logic)
[![License](https://img.shields.io/badge/License-MIT-DFB86C?style=for-the-badge)](LICENSE)

*Warm Paper acoustic editorial design paired with Obsidian Dark Glassmorphism system overlays — engineered to bring universal 10-band parametric DSP, phone-mic L/R balancing, system-wide connection cards, and low-latency speech translation to any Bluetooth headset.*

---

</div>

## Visual Companion Showcase

Rendered across **Warm Paper** (`#F9F6F0`), **Obsidian Dark** (`#0F0E0D`), and floating **Obsidian Glassmorphism** (`rgba(15, 14, 13, 0.82)`) surfaces using Wavers' five-typeface stack (`Cormorant Garamond`, `Source Serif 4`, `Antic`, `Comfortaa`, `Inconsolata`):

| Connection Popup | Studio Hub | Tuner Lab EQ | Auto Balancer | Live Translate (Dark) |
| :---: | :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/01-connection-popup.png" alt="Obsidian Connection Popup" width="100%" /> | <img src="docs/screenshots/02-studio-hub.png" alt="Wavers Studio Hub" width="100%" /> | <img src="docs/screenshots/03-tuner-eq-lab.png" alt="Tuner Lab 10-Band EQ" width="100%" /> | <img src="docs/screenshots/04-auto-balancer.png" alt="Phone-Mic Auto Balancer" width="100%" /> | <img src="docs/screenshots/05-live-translate-obsidian.png" alt="Obsidian Dark Live Translate" width="100%" /> |

---

## Core Architecture & Engineering

### 1. Real-Time Android Audio DSP (`AndroidAudioEngine` & `FxSoundPresets`)
- **Parametric 10-Band EQ & Master Stage**: Attaches Android `DynamicsProcessing` (API 28+) or legacy `Equalizer` (`AudioManager` routing), exposing per-band gain (`-12..+12 dB`), per-band `Q` (`0.4..4.0`), `Master Gain`, `Volume Leveling` (`0..10 dB`), and global `Filter Q`.
- **25 Built-In Presets + SQLite Custom Profiles**: Ships **13 Factory presets** (flat through `General`, `Movies`, `Music`, `Bass Boost`, `Voice`, `Gaming`, `Volume Boost`, etc.) and **12 User Pack presets** with `0–127` `.fac` integer macro normalization (`Clarity`, `Ambience`, `Surround`, `Dynamic Boost`, `Bass Boost`), plus user save/rename/delete persistence in Room (`custom_presets`).
- **Live Chord Auditioning**: Synthesizes real harmonic audition tones through `AudioTrack` (`44.1 kHz`) shaped immediately by active EQ, FX macros, and L/R channel balance—even before pressing play in another app.

### 2. Truthful Bluetooth Hardware Protocol Layer (`BluetoothProtocolRegistry`)
- **Live Radio & Route Discovery**: Combines `BluetoothManager`, `BluetoothA2dp` service proxies, `AudioManager.getDevices()`, and `AudioDeviceCallback` to detect genuinely connected headsets, sample rate (`Hz`), codec (`A2DP` / `LC3`), and OS-reported buffer latency (`ms`) alongside HFP/BLE battery telemetry when exposed.
- **No Fake Controls**: Enforces explicit `SupportTier` contracts (`UNIVERSAL`, `BLE_GENERIC`, `VENDOR_GATT`, `UNSUPPORTED`) via `ProtocolAdapter`. Universal DSP works on any Bluetooth headset or speaker; ANC modes and touch-gesture remapping remain locked in honest read-only mode unless the headset exposes matching vendor BLE GATT UUIDs.

### 3. System-Wide Obsidian Overlay & Quick Settings (`BluetoothPopupOverlayController` & `WaversPopupTileService`)
- **Outside-App Connection Card**: `BluetoothConnectionReceiver` listens for `ACL_CONNECTED`, `A2DP`, `HFP`, disconnect, and battery broadcasts (`BATTERY_LEVEL_CHANGED`) to launch an animated `TYPE_APPLICATION_OVERLAY` glass card showing the device's saved Room preset (falling back gracefully to heads-up notifications without overlay permission).
- **Quick Settings Tile & Shade Media Controller**: Registerable Android Quick Settings tile (`TileService`) opens the Wavers popup over any app; `WaversMediaListenerService` + `UniversalMediaController` sync track metadata, artist, album art, and progress ring across media apps and browser tabs with optional notification-shade playback + preset cycling buttons (`WaversMediaNotificationController`).

### 4. Phone-Mic L/R Auto Balancer (`BalanceScreen` & `AndroidAudioEngine`)
- **Acoustic Sweep Calibration**: Generates isolated left and right test signals (`Pink Noise`, `1 kHz Tone`, `Vocal Sweep`), samples ambient noise and per-earbud SPL via `AudioRecord` (`RECORD_AUDIO`), computes exact `dB` asymmetry, and compensates perceived channel imbalance automatically (`-45%..+45%` recommended offset; `-100%..+100%` manual override).

### 5. Gemini Live Translate (`GeminiTranslateService` & `SpeechPipeline`)
- **Speech Capture -> Structured JSON -> Spoken Route**: Streams on-device `SpeechRecognizer` partials into structured-schema `Firebase.ai` Gemini calls across 7 languages (`English`, `Hindi`, `Japanese`, `Spanish`, `French`, `German`, `Korean`) and 3 modes (`Earbud Listen`, `Conversation`, `Ambient`), spoken back via `TextToSpeech`.
- **Dual Speed Tiers**: `FAST` targets `gemini-3.5-flash-lite` (`ThinkingLevel.MINIMAL`) for lower spoken latency; `QUALITY` uses `gemini-4-hydrogen` (`ThinkingLevel.LOW`) with automatic failover to `gemini-3.5-flash-lite` on timeout, quota (`429`), or transient `503`/`504` errors—backed by `AppCheckInit` and zero client-embedded Gemini API keys.

### 6. Volume Safety & On-Device Privacy Diagnostics
- **Auto-Restore Volume & Hearing Guard**: Saves per-headset music stream volume (`saved_volume_percent`) in Room, restores it on reconnect, and raises non-intrusive break/high-volume warnings (`≥ 85%` threshold or continuous minutes threshold).
- **Local Crash Reporting (`CrashReporter`)**: Captures uncaught exceptions with device/API/thread stack traces into app-private `filesDir/crash_logs/` with inspect/copy/share controls inside the in-app menu (tapping the Wavers logo).

---

## Project Structure

```text
wavers/
├── app/
│   ├── build.gradle.kts
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── java/com/example/
│       │   ├── MainActivity.kt              # Edge-to-edge Compose host & permissions
│       │   ├── WaversApplication.kt         # Early CrashReporter initialization
│       │   ├── AppCheckInit.kt              # Debug / Play reCAPTCHA App Check setup
│       │   ├── audio/                       # DSP engine, BT registry, overlay, media & translate
│       │   │   ├── AndroidAudioBridge.kt
│       │   │   ├── AndroidAudioEngine.kt
│       │   │   ├── BluetoothConnectionReceiver.kt
│       │   │   ├── BluetoothEventBus.kt
│       │   │   ├── BluetoothPopupOverlayController.kt
│       │   │   ├── BluetoothProtocolRegistry.kt
│       │   │   ├── GeminiTranslateService.kt
│       │   │   ├── SpeechPipeline.kt
│       │   │   ├── UniversalMediaController.kt
│       │   │   ├── WaversMediaListenerService.kt
│       │   │   ├── WaversMediaNotificationController.kt
│       │   │   └── WaversPopupTileService.kt
│       │   ├── data/                        # Room DB, DAOs, DeviceCatalog, 25 FxSound presets
│       │   ├── diagnostics/CrashReporter.kt # Local-only stack trace manager
│       │   ├── domain/AudioModels.kt        # Immutable state & hardware bridge contracts
│       │   └── ui/
│       │       ├── WaversViewModel.kt       # Coalesced DSP apply, calibration & hearing guard
│       │       ├── components/              # ConnectionPopup, FloatingNav, EqCurveChart, Dialer
│       │       ├── screens/                 # Studio, Tuner, Control, Balance, Translate
│       │       └── theme/                   # Warm Paper, Obsidian Dark, Typography & Motion
│       └── res/                             # Adaptive icons, custom fonts, localized strings
├── docs/screenshots/                        # Banner & UI showcase screens
├── gradle/libs.versions.toml                # AGP 9.1.1, Kotlin 2.4.21, Compose BOM 2026.06.01
├── gradlew / gradlew.bat
└── LICENSE
```

---

## Least-Privilege Permissions & Privacy

| Permission | Purpose | Optional? |
| :--- | :--- | :--- |
| `BLUETOOTH_CONNECT` / `BLUETOOTH_SCAN` (`neverForLocation`) | Discover paired headsets, active codec, & battery without requesting location | Yes |
| `MODIFY_AUDIO_SETTINGS` | Route audio output between Bluetooth earbuds and phone speaker | Core DSP |
| `RECORD_AUDIO` | On-demand L/R phone-mic SPL calibration & Live Translate speech input | Yes |
| `SYSTEM_ALERT_WINDOW` | Show outside-app Obsidian Glass pairing card on headset connection | Yes (falls back to notification) |
| `BIND_NOTIFICATION_LISTENER_SERVICE` | Read active media title, artist, album art, and playback progress (`UniversalMediaController`) | Yes |
| `POST_NOTIFICATIONS` | Notification-shade media controls, pinned popup shortcut, & hearing reminders | Yes |

- Presets, EQ tuning, Room device profiles (`device_profiles`, `custom_presets`, `transcript_lines`), and crash logs remain on-device. No telemetry SDKs or ads are included.

---

## Build & Verification

### Prerequisites
- Android Studio / JDK 17+ (`JAVA_HOME` configured) and Android SDK (`compileSdk 37`, `minSdk 24`).
- Optional: Add your own `google-services.json` under `app/` to enable Firebase AI Logic Live Translate against your Firebase project (builds smoothly without it via `MissingGoogleServicesStrategy.WARN`).

### Run Locally
```bash
# Clone the repository
git clone https://github.com/NIGHTMARE-personal/wavers.git
cd wavers

# Run local JVM & Robolectric unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

On Windows PowerShell:
```powershell
.\gradlew.bat testDebugUnitTest
.\gradlew.bat assembleDebug
```

---

<div align="center">
<sub>Engineered with precision by <b>NIGHTMARE</b> &bull; Built under <b>NIGHTMARE-PROJECTS</b> &bull; <a href="LICENSE">MIT License</a></sub>
</div>

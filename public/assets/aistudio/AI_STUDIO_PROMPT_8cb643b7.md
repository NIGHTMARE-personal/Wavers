# Wavers — Google AI Studio Engineering Handoff & Build Prompt

> **How to use**: Upload `wavers-frontend.zip` (or paste the project files) into Google AI Studio Build, then paste the **Master Build Prompt** block below verbatim. Every design token, component boundary, FxSound curve, and hardware bridge contract is already implemented in this repo.

---

## MASTER BUILD PROMPT (Copy-Paste Into Google AI Studio)

```text
You are a senior systems, audio DSP, and full-stack TypeScript engineer integrating real backend/native hardware capabilities into the existing **Wavers** frontend repository. Do NOT redesign, recolor, replace fonts, remove animations, or alter the layout of the existing UI unless required to wire real data or fix a runtime bug.

### 1. Product Overview
**Wavers** is a mobile-first (`390px–430px` core shell, centered studio frame on desktop) Bluetooth earphone companion and acoustic tuning studio. It ships with 5 primary views behind a floating Obsidian Dark Glassmorphism capsule nav (`Studio`, `Tuner Lab`, `Control`, `Balance`, `Live Translate`), a zoom-in outline-only `Presets` overlay with an `Earbuds / Phone Speaker` output source switcher, and an Apple-style spring-animated Obsidian Glass Bluetooth connection popup.

### 2. Non-Negotiable Visual & Design-System Contract
- **Theme Tokens (`src/styles.css`)**: ALL colors, gradients, radii, shadows, and fonts live in CSS custom properties. Dual theme via `document.documentElement.dataset.theme` (`"paper"` default `#F9F6F0 / #3C322C`, `"obsidian"` `#0F0E0D / #F2ECE2`). Floating navigation capsule and pairing popup ALWAYS use Obsidian Dark Glassmorphism (`rgba(15,14,13,0.82)`, `backdrop-filter: blur`, crisp `rgba(255,255,255,0.18)` border).
- **Zero Hardcoded Colors**: Never introduce arbitrary hexes (`bg-[#...]`), `bg-white`, `bg-black`, `text-white`, or `border-gray-200` inside `.tsx` components. Add new colors to `src/styles.css` first.
- **Exact 5-Font Stack (loaded via `<link>` in `index.html`, do NOT move to CSS `@import`)**:
  1. `Cormorant Garamond` (`--font-display`) — hero titles, wordmark, view headers, device names
  2. `Source Serif 4` (`--font-editorial`) — subheadings, notes, Live Translate transcript lines
  3. `Antic` (`--font-sans`) — body text, row labels, secondary UI
  4. `Comfortaa` (`--font-pill`) — pairing popup copy, pill buttons, mode capsules, rotary dial labels
  5. `Inconsolata` (`--font-mono`, `tabular-nums`) — `Hz`, `dB`, battery `%`, latency `ms`, codec specs, `10px` uppercase `tracking-[0.28em]` `.micro-label`
- **Motion**: Wrap root in `<MotionConfig reducedMotion="user">` (already wired). Preserve:
  - Apple-style spring slide-up/scale pairing popup (`ConnectionPopup.tsx`)
  - Rising/setting horizon Sun ↔ Moon toggle (`ThemeToggle.tsx`)
  - Zoom-in `PresetsOverlay.tsx` (matching `var(--color-paper)` background, transparent outline-only pills, bottom-center `Earbuds / Phone Speaker` outline toggle)
  - Morphing Catmull-Rom spline EQ curve (`EqCurveSvg.tsx`)
  - Open-canvas split half-circle rotary language dialers (`HalfCircleDialer.tsx`) using a native `{ passive: false }` wheel listener

### 3. Architecture & File Map
- `src/types/audio.ts` — Core TypeScript domain models & `AudioHardwareBridge` interface
- `src/data/fxsoundPresets.ts` — **26 verbatim presets** extracted from FxSound 1.2.16.0:
  - 1 custom tweak (`Movies Custom` — Band 4 `396.85 Hz` dipped to `-5.0 dB`)
  - 13 unique factory presets (`Default` through `Transcription`)
  - 12 user-pack genre presets (only 4 distinct macro curves; `DUPLICATE_CURVE_SUMMARY` documents overlaps)
  - Raw `.fac` `Main[0..5]` (0–127) normalized to `0.0–10.0` via `raw / 12.7`: `Main[0]=Clarity`, `Main[1]=Ambience`, `Main[2]=Reserved(0)`, `Main[3]=Surround`, `Main[4]=Dynamic Boost`, `Main[5]=Bass Boost`; `Integer[0..4]` map module on/off flags.
- `src/data/devices.ts` — 3 device capability profiles (`TWS Studio Buds`, `XM-Pro Reference`, `T800ultra2`), gesture actions, supported languages, seed transcript
- `src/lib/audioEngine.ts` — Real browser Web Audio API engine: 10-band `BiquadFilterNode` chain (lowshelf + 8 peaking + highshelf) → `StereoPannerNode` → `GainNode`, audition chord generator, `pink_noise` / `tone_1k` / `vocal_sweep` per-channel test playback, and `getUserMedia` RMS microphone dB sampler
- `src/lib/audioBridge.ts` — **PRIMARY INTEGRATION BOUNDARY** (`AudioHardwareBridge`). Swap mock methods here without rewriting UI components.
- `src/components/`:
  - `StudioView.tsx` — Device switcher, hero card, radial battery rings, active FxSound sparkline, honest Bluetooth capability matrix
  - `TunerView.tsx` — Minimal `Tuner Lab` header, `Audition`, outlined `Presets` trigger, 10-band spline + vertical sliders, 5 Harmonic Shaping macro sliders
  - `PresetsOverlay.tsx` — Zoom-in outline-only preset grid + bottom-center `Earbuds / Phone Speaker` output source switcher
  - `ControlView.tsx` — ANC/Adaptive/Ambient + depth slider + independent L/R touch gesture mapping (strictly gated by `capabilities.*.vendor_gatt`)
  - `BalanceView.tsx` — L/R dB comparison bars, 4-step phone-mic calibration wizard, per-side playback, `-100..+100` stereo offset slider
  - `TranslateView.tsx` — Open-canvas split half-circle rotary language dialers (`FROM` / `TO`), mode pills, live waveform, minimalist hairline transcript stream
  - `ConnectionPopup.tsx` — Obsidian Glass pairing modal
  - `FloatingNav.tsx` — Floating Obsidian Glass 5-tab capsule with `layoutId` spring pill
  - `ThemeToggle.tsx` — Compact `28px` horizon-animated Sun ↔ Moon switch
  - `EarbudArt.tsx`, `BatteryRing.tsx`, `CapabilityBadge.tsx`, `EqCurveSvg.tsx`, `StudioAside.tsx`

### 4. Mandatory Bluetooth Hardware Truthfulness (If-Then Rules)
Do NOT fake unsupported Bluetooth features or hide protocol limits:
- **IF** the operation is software audio DSP (`10-band EQ`, `FxSound macros`, `L/R stereo balance`, `phone-mic L/R sweep calibration`, `Live Translate` mic-to-output routing) → **THEN** enable it universally for **any** Bluetooth A2DP/HFP device.
- **IF** the operation toggles hardware internals (`ANC / Adaptive / Transparency`, `cancellation depth`, `double/triple/hold gesture remapping`, `individual L/R/Case battery`) → **THEN** gate it behind `capabilities.<feature> === "vendor_gatt"` (or `"ble_generic"` for partial BLE Battery Service). If a generic A2DP device connects, keep those UI controls visibly locked with `No BT Register` badges instead of pretending writes succeeded.
- **IF** running purely in a web browser (no native Android/iOS host bridge) → **THEN** expose Web Audio DSP + optional Web Bluetooth GATT probing (`navigator.bluetooth`, noting Chrome/Android limitations) and clearly reflect simulated fallback states where OS-level A2DP hooks are unavailable.

### 5. Exact Integration Tasks (Implement Inside `src/lib/audioBridge.ts` & New Backend/Service Modules)
1. **EQ & FxSound Macros (`applyEqProfile`)**:
   - Web runtime: keep `audioEngine.updateEq(bands, macros)` active and optionally extend `audioEngine.ts` to support processing a user-selected audio stream/file or microphone passthrough.
   - Native Android wrapper (if building APK/Capacitor): bind `DynamicsProcessing` / `Equalizer` API against the active media session or global mix (`sessionId = 0`) using the exact `bands` (`frequency`, `gain`) and macro curves.
2. **Auto Balance (`applyBalance` + `sampleMicDb`)**:
   - Map `balancePercent` (`-100..+100`) to `StereoPannerNode` / native channel gain balance.
   - Keep `sampleMicDb()` real-time RMS sampling on Left sweep then Right sweep with an explicit ambient noise check; handle denied mic permissions gracefully without crashing or inventing false "measured" claims (tag simulated results explicitly).
3. **Output Source Switching (`outputSource: "earbuds" | "phone_speaker"`)**:
   - Web: where supported (`HTMLMediaElement.setSinkId` / `AudioContext.setSinkId`), enumerate `navigator.mediaDevices.enumerateDevices()` audio outputs and bind the selected Bluetooth headset vs built-in speaker.
   - Native Android: route via `AudioManager.setCommunicationDevice()` / `MEDIA` routing.
4. **Live Translate (`translateUtterance` + Audio Pipeline)**:
   - Integrate **directly** with the official **Google Gemini API** (`@google/genai`, `gemini-2.5-flash` or Gemini Live Audio API). Read `GEMINI_API_KEY` from secure server/environment variables — never hardcode secrets into client bundles and never route through third-party AI proxy gateways.
   - Pipeline: Phone mic capture → Gemini speech transcription + translation (`sourceLang` → `targetLang`, honoring `earbud_listen`, `conversation`, `ambient` modes) → TTS / audio playback routed to `outputSource` (`earbuds` or `phone_speaker`) → append `{ id, timestamp, speaker, sourceLang, sourceText, translatedLang, translatedText }` into the minimalist transcript stream.
   - Handle `429 RESOURCE_EXHAUSTED` and `503` errors with clean inline/toast recovery messages.
5. **Vendor Hardware (`setAncMode`, `setGestureMapping`)**:
   - Implement an extensible vendor protocol registry (`ProtocolAdapter`) keyed by Bluetooth device name / GATT service UUID. Return `{ ok: false, reason }` cleanly when no adapter matches so the UI keeps the honest locked state.
6. **Persistent Per-Device Profiles**:
   - Persist each device's chosen `activePresetId`, custom `bands`, `macros`, `savedBalance`, `lastMeasuredLeftDb/RightDb`, and `outputSource` in `localStorage` (web) or Room/SQLite/RLS-protected backend keyed by `device.id` (and `user?.id` if auth is added).
7. **Build & Regression Gate**:
   - Preserve `npm run typecheck` (`tsc --noEmit`) and `npm run build` (`vite build`) with zero errors.
   - Keep `prefers-reduced-motion` compliance, `aria-label`s on icon-only controls, `overflow-x-clip` preventing horizontal scroll at `390px`, and zero raw hex color strings inside `.tsx` files.

### 6. Deliverables Expected From You
1. Cleanly implemented real Gemini Live Translate service + typed error handling (no hardcoded API key).
2. Persistent per-device acoustic profiles + `setSinkId` / audio output routing where supported.
3. Extensible `ProtocolAdapter` skeleton for BLE GATT devices + honest capability fallback UI.
4. Brief engineering summary listing what works universally in browser vs what requires native Android/Kotlin permissions (e.g. `BLUETOOTH_CONNECT`, `MODIFY_AUDIO_SETTINGS`, `RECORD_AUDIO`).
```

---

## Quick Repo Verification
- TypeScript: `npm run typecheck` (`tsc --noEmit` — exit `0`)
- Production bundle: `npm run build` (`vite build` — exit `0`)
- Token discipline: `0` hardcoded hex utilities in `src/components/*.tsx` and `src/App.tsx`
- Environment variable required when wiring Gemini: `GEMINI_API_KEY` (server/runtime only, never exposed via `VITE_*` in client bundles)

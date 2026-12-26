# Wavers — Design Brief & AI Studio Handoff Specification

## 1. Archetype & Core Mission
- **Product**: Wavers — Universal Bluetooth Earphone Companion & Acoustic Studio Frontend
- **Target**: Mobile-first companion shell (390px native feel) with adaptive desktop studio frame & fluid toggle.
- **Role**: Pure frontend & typed hardware-bridge contract. Backend/native Android Bluetooth GATT, OS DSP, and Gemini Live Translate audio pipeline plug into `src/lib/audioBridge.ts` inside Google AI Studio Build.

## 2. Aesthetic Direction (Confirmed Pre-Flight)
- **Theme Mode**: Dual theme toggle — **Warm Paper** default (`#F9F6F0` / `#3C322C`) + **Obsidian Dark** (`#0F0E0D` / `#F2ECE2`).
- **Floating Overlays**: **Obsidian Dark Glassmorphism** (`rgba(15, 14, 13, 0.80)`, `backdrop-blur-xl`, crisp `rgba(255, 255, 255, 0.18)` border) for the Apple-style animated connection popup and floating bottom navigation capsule.
- **Signature Move**: Editorial acoustic luxury — Warm Paper serif precision paired with an Obsidian Glass spring-animated pairing modal showing sculpted earbuds, radial L/R/Case battery rings, Bluetooth codec handshake, and instant FxSound preset badge.

## 3. Exact Color Tokens (`src/styles.css`)
| Token | Warm Paper (Default) | Obsidian Dark |
|---|---|---|
| `--color-paper` | `#F9F6F0` | `#0F0E0D` |
| `--color-surface` | `#F2ECE1` | `#171513` |
| `--color-surface-elevated` | `#FFFDF9` | `#201D1A` |
| `--color-ink` | `#3C322C` | `#F2ECE2` |
| `--color-ink-muted` | `#6B5D53` | `#B2A79B` |
| `--color-ink-subtle` | `#918276` | `#7E746A` |
| `--color-gilt` | `#B0873E` | `#D6AE63` |
| `--color-accent` | `#B85D43` | `#DC7B5E` |
| `--color-sage` | `#466855` | `#7CA88F` |
| `--color-ring` | `rgba(60, 50, 44, 0.09)` | `rgba(255, 248, 236, 0.12)` |

## 4. Typography System (5 User-Specified Fonts)
1. **Cormorant Garamond** (`--font-display`): Hero titles, connected device name, section headings.
2. **Source Serif 4** (`--font-editorial`): Subheadings, acoustic descriptions, Live Translate dialogue transcripts.
3. **Antic** (`--font-sans`): Body copy, navigation labels, gesture rows, secondary descriptions.
4. **Comfortaa** (`--font-pill`): Apple-style connection popup title/copy, pill buttons, mode capsules, friendly messages.
5. **Inconsolata** (`--font-mono`): Numeric telemetry (`Hz`, `dB`, battery `%`, latency `ms`, codec specs) and uppercase micro-labels (`text-[10px] tracking-[0.28em] uppercase`).

## 5. Hardware Capability Truthfulness (If-Then Rules)
- **Universal DSP** (`10-band EQ`, `FxSound macros`, `L/R balance`, `phone-mic L/R sweep calibration`, `Live Translate` speaker/mic routing): Works on **any** Bluetooth A2DP/HFP headphone.
- **Vendor Hardware** (`ANC / Transparency / Adaptive`, `Touch/Hold Gesture Remapping`, `Individual L/R/Case Battery`): Requires vendor-specific BLE GATT/RFCOMM protocol (or BLE Battery Service for partial battery). UI explicitly surfaces capability badges and graceful disabled states rather than faking hardware control.
- **Mock Switcher Included**: `TWS Studio Buds` (Generic + BLE Battery), `T800ultra2` (Generic A2DP only), `XM-Pro Reference` (Full Vendor GATT Demo) — allowing instant testing of all capability states.

## 6. FxSound Preset Audit (Extracted from Disk)
- **13 Unique Factory Presets** copied verbatim from `C:\Program Files\FxSound LLC\FxSound\Factsoft\*.fac`.
- **1 Active User Custom Tweak** (`Movies Custom`) from `C:\Users\Amits\AppData\Roaming\FxSound\AutoSave\Movies.fac` (Band 4 `396.85 Hz` dipped to `-5.0 dB`).
- **12 User Pack Presets** from `C:\Users\Amits\AppData\Roaming\FxSound\Presets\*.fac` — flagged with exact duplicate-curve groups (only 4 unique curves across 12 files).
- **Main parameter scaling**: `.fac` integer range `0–127` normalized to `0.0–10.0` UI scale (`raw / 12.7`).
  - `Main 0` → Clarity · `Main 1` → Ambience · `Main 2` → Reserved (`0`) · `Main 3` → Surround Sound · `Main 4` → Dynamic Boost · `Main 5` → Bass Boost.
  - `Integer[0..4]` → On/Off toggle flags for the 5 FX modules.

## 7. Stitch MCP Concept Reference
- Project ID: `2730221414576650617`
- Design System Asset: `assets/8198568793020189078`
- Generated Mobile Concept Screens: Wavers Studio, Tuner Lab, Auto Balancer, Control & Connect Popup, Live Translate.

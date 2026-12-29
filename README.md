<p align="center">
  <img src="docs/logo.png" alt="Calarm Logo" width="120" />
</p>

<h1 align="center">Calarm</h1>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-6B8AFF.svg" alt="License: GPL v3" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF.svg" alt="Kotlin" /></a>
  <a href="https://github.com/LoLyeah/Calarm/actions/workflows/android.yml"><img src="https://github.com/LoLyeah/Calarm/actions/workflows/android.yml/badge.svg" alt="Android CI" /></a>
</p>

<p align="center">
  <strong>Calarm</strong> is a free, open-source (<strong>GPL-3.0</strong>) Kotlin Android alarm &amp; reminder app built around <strong>reusable Day Templates</strong>, <strong>JSON &amp; XML import/export</strong>, <strong>vibrate-only alerts</strong>, <strong>quick delay / cascade shifting</strong>, and a <strong>Liquid Glass &times; Material 3 Expressive</strong> interface.
</p>

## Screenshots

<p align="center">
  <img src="docs/screenshots/today.jpg" alt="Today's Flow Timeline" width="215" />
  <img src="docs/screenshots/templates.jpg" alt="Day Templates & JSON/XML Import/Export" width="215" />
  <img src="docs/screenshots/calendar.jpg" alt="Template Calendar & Date Pinning" width="215" />
  <img src="docs/screenshots/ringing.jpg" alt="Full-Screen Liquid Glass Ringing Screen" width="215" />
</p>

## Key Features
- **Day Templates**: Bundle multiple alarms (full-screen wake-up) and reminders (gentle alerts) into reusable routines like *Weekday Flow*, *Exam Day*, *Weekend Recharge*, or *Hydrate & Vitamins*.
- **Flexible Activation Rules**:
  - **Daily** (every day or every *N* days)
  - **Weekly** (custom weekday selection)
  - **Specific Dates** (calendar picker & one-tap date pinning)
  - **Overlay Mode** (stack a template like *Hydrate & Vitamins* alongside any other day template)
  - Automatic precedence: `Specific Date > Weekly > Daily`
- **Import & Export (JSON & XML)**:
  - Export individual templates or full packs to `.calarm.json` or `.calarm.xml` via Storage Access Framework, Share Sheet, or clipboard.
  - Import with automatic format detection, schema validation, preview dialog, and conflict handling (*Keep Both* or *Replace*).
- **Variable Vibration Patterns & Tactile Signatures**:
  - 10 distinct presets grouped into **Subtle & Distinct** (*Soft Tap*, *Double Tap*, *Triple Tick*, *Dot-Dash*, *Breathing*, *Gentle Pulse*) and **Firm & Alarm** (*Heartbeat*, *Steady*, *Escalating*, *Urgent SOS*).
  - Continuous **Intensity (25%–100%)** and **Tempo (0.6×–1.6×)** sliders with live visual waveform preview and instant **Feel** haptic playback across all 4 priority tiers (including subtle Low-priority reminders & pre-reminder nudges).
  - **Custom Tap Rhythm Composer**: tap out your own 2–8 tap signature so you recognize alerts in your pocket without looking — fully preserved in JSON & XML exports.
  - Per-item **Sound + Vibrate**, **Vibrate Only**, or **Sound Only**, plus gradual volume crescendo, configurable snooze, and dismiss challenges.
- **Quick Delay & Cascade Template Shift**:
  - Expressive **Delay** split-button (`+5m`, `+10m`, `+15m`, `+30m`, `+1h`, or custom) on every card, pre-ring notification, and the floating **Next Up** mini-bar.
  - **Cascade Shift**: Shift the remaining items in today's template together when your morning starts late.
- **Live Island & OEM Status Capsule Support**:
  - Built on **Android 16+ Live Updates** (`POST_PROMOTED_NOTIFICATIONS`, `setRequestPromotedOngoing`, `setShortCriticalText`, `Notification.ProgressStyle`, and live countdown chronometer) for cross-brand capsule integration:
    - **Vivo / iQOO** — *Origin Island* (OriginOS 6+)
    - **Samsung** — *Now Bar & Live Notifications* (One UI 7/8+)
    - **Xiaomi / Redmi / POCO** — *Hyper Island / Super Island* (Android 16 Live Updates + HyperOS `miui.focus.param` payload)
    - **OPPO / OnePlus / Realme** — *Live Alerts / Fluid Cloud* (ColorOS / OxygenOS / Realme UI)
    - **Honor** — *Magic Capsule* (MagicOS) & **Pixel / AOSP** — *Android 16 Live Updates*
  - Configurable visibility window (*Off*, *Pre-ring & Snooze*, *2h before*, *Always next*) plus a 1-tap **Test Capsule** preview in Settings.
- **Liquid Glass × Material 3 Expressive UI & Custom Backdrops**:
  - Built with Jetpack Compose, **Material 3 Expressive (`1.5.0`)** (`MaterialExpressiveTheme`, `MotionScheme.expressive()`, `MaterialShapes`, `SplitButtonLayout`, `ToggleButton`, `LinearWavyProgressIndicator`), and **Haze (`2.3.0` `haze-glass` + `hazeGlassContainer`)**.
  - **Backdrop Studio** in Settings: choose **Material 3 Dynamic (Material You)**, **AMOLED Pure Black**, **Paper White (Light Liquid Glass)**, **5 Studio Gradients** (*Slate Mist*, *Nordic Dawn*, *Warm Dusk*, *Deep Forest*, *Oceanic*), **Template Tint**, or your own **Custom Wallpaper** with adjustable contrast scrim & automatic light/dark text polarity.
  - Configurable blur quality (*Liquid Glass*, *Soft Blur*, *Solid Material*).
- **Built-In GitHub Update Checker**:
  - Checks [GitHub Releases](https://github.com/LoLyeah/Calarm/releases) directly over HTTPS with zero tracking or third-party update SDKs.
  - Optional daily auto-check on launch, manual **Check Now** in Settings, release notes preview, skip-version option, and in-app APK download with progress bar & 1-tap system install.

## Building from Source
Requirements: **JDK 17** and **Android SDK (API 37)**.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## License
Calarm is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full terms.

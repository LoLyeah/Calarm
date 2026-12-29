# Calarm

**Calarm** is a free, open-source (GPL-3.0) Kotlin Android alarm & reminder app built around **reusable Day Templates**, **JSON & XML import/export**, **vibrate-only alerts**, **quick delay / cascade shifting**, and a **BitChord-inspired Liquid Glass + Material 3 Expressive** interface.

## Key Features
- **Day Templates**: Bundle multiple alarms (full-screen wake-up) and reminders (gentle alerts) into reusable routines like *Weekday Flow*, *Exam Day*, *Weekend Recharge*, or *Medication*.
- **Flexible Activation Rules**:
  - **Daily** (every day or every *N* days)
  - **Weekly** (custom weekday selection)
  - **Specific Dates** (calendar picker & one-tap date pinning)
  - **Overlay Mode** (stack a template like *Hydrate & Vitamins* alongside any other day template)
  - Automatic precedence: `Specific Date > Weekly > Daily`
- **Import & Export (JSON & XML)**:
  - Export individual templates or full packs to `.calarm.json` or `.calarm.xml` via Storage Access Framework, Share Sheet, or clipboard.
  - Import with automatic format detection, schema validation, preview dialog, and conflict handling (*Keep Both* or *Replace*).
- **Vibrate-Only & Custom Alert Profiles**:
  - Per-item **Sound + Vibrate**, **Vibrate Only** (zero audio, custom vibration waveforms), or **Sound Only**.
  - Gradual volume crescendo, configurable snooze duration + quick snooze chips (`+5m`, `+15m`, `+30m`), and dismiss challenges (*Tap*, *Slide*, *Math*).
- **Quick Delay & Cascade Template Shift**:
  - Expressive **Delay** split-button (`+5m`, `+10m`, `+15m`, `+30m`, `+1h`, or custom) on every card, pre-ring notification, and the floating **Next Up** mini-bar.
  - **Cascade Shift**: Shift the remaining items in today's template together when your morning starts late.
- **BitChord-Inspired Liquid Glass + Material 3 Expressive UI**:
  - Built with Jetpack Compose, **Material 3 Expressive** (`MaterialExpressiveTheme`, `MotionScheme.expressive()`), and **Haze (`haze-glass` + `haze-blur`)** over a dynamic template-tinted ambient glow canvas.
  - Configurable blur quality (*Liquid Glass*, *Soft Blur*, *Solid Material*) in Settings.

## Building from Source
Requirements: **JDK 17** and **Android SDK (API 37)**.

```bash
./gradlew testDebugUnitTest assembleDebug
```

Debug APK output: `app/build/outputs/apk/debug/app-debug.apk`.

## License
Calarm is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full terms.

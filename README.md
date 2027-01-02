<p align="center">
  <img src="docs/logo.png" alt="Calarm Logo" width="112" />
</p>

<h1 align="center">Calarm</h1>

<p align="center">
  <a href="LICENSE"><img src="https://img.shields.io/badge/License-GPLv3-6B8AFF.svg" alt="License: GPL v3" /></a>
  <a href="https://kotlinlang.org"><img src="https://img.shields.io/badge/Kotlin-2.4-7F52FF.svg" alt="Kotlin" /></a>
  <a href="https://github.com/LoLyeah/Calarm/actions/workflows/android.yml"><img src="https://github.com/LoLyeah/Calarm/actions/workflows/android.yml/badge.svg" alt="Android CI" /></a>
  <a href="https://github.com/LoLyeah/Calarm/releases"><img src="https://img.shields.io/github/v/release/LoLyeah/Calarm?color=4CD4A9&label=Release" alt="Latest Release" /></a>
</p>

<p align="center">
  A free, open-source Android alarm &amp; reminder app built around <strong>reusable Day Templates</strong>, <strong>4-tier priority alerts</strong>, <strong>custom tactile vibrations</strong>, and an <strong>adaptive Liquid Glass &times; Material 3 Expressive</strong> UI.
</p>

## Screenshots

<table>
  <tr>
    <td align="center" width="20%"><img src="docs/screenshots/today.jpg" alt="Today timeline" /></td>
    <td align="center" width="20%"><img src="docs/screenshots/templates.jpg" alt="Day templates" /></td>
    <td align="center" width="20%"><img src="docs/screenshots/calendar.jpg" alt="Template calendar" /></td>
    <td align="center" width="20%"><img src="docs/screenshots/ringing.jpg" alt="Full-screen ringing" /></td>
    <td align="center" width="20%"><img src="docs/screenshots/settings.jpg" alt="Settings hub" /></td>
  </tr>
  <tr>
    <td align="center"><sub><b>Today</b></sub></td>
    <td align="center"><sub><b>Templates</b></sub></td>
    <td align="center"><sub><b>Calendar</b></sub></td>
    <td align="center"><sub><b>Ringing</b></sub></td>
    <td align="center"><sub><b>Settings</b></sub></td>
  </tr>
</table>

## Features

- **Day Templates & Calendar Pinning** — Group alarms and reminders into reusable routines (*Weekday Flow*, *Weekend Recharge*, *Exam Day*) with Daily, Weekly, Specific Date, and stackable Overlay rules (`Specific Date > Weekly > Daily`).
- **4-Tier Priority & Anti-Ignore Safety Net** — Scale alerts from quiet Low reminders and vibrate-only Medium nudges to full-screen High alarms and escalating Very High takeovers with dismissal gates (*Hold*, *Drag*, *Math*, *Pattern*, *Wake Phrase*) and one-tap **Bedside Nightstand OLED** dimming.
- **Quick Delay & Cascade Shift** — Postpone a single item (`+5m` to `+1h` or custom) from any card, notification, or the floating *Next Up* bar, or shift the rest of today's routine together.
- **Vibration Studio & LRA Haptics** — Tune 10 presets with intensity and tempo sliders, preview live on your linear motor, or tap out custom 2–8 beat pocket signatures.
- **Live Capsule Support** — Android 16+ Live Updates countdown capsule across Pixel/AOSP, Vivo Origin Island, Samsung Now Bar, Xiaomi Hyper Island, OPPO/OnePlus/Realme Live Alerts, and Honor Magic Capsule (*Off*, *5m before*, *Pre-ring & Snooze*, *2h before*, *Always next*).
- **JSON/XML Import, Export & AI Prompts** — Share or back up templates as `.calarm.json` / `.calarm.xml`, or generate a ready-to-paste prompt for any AI to create schedules for you.
- **Adaptive Liquid Glass UI** — Material 3 Expressive layouts across phones, foldables, and tablets with Backdrop Studio (*Material You*, *AMOLED Black*, *Paper White*, gradients, custom wallpapers) and a 4-category searchable Settings hub.
- **Privacy-First Distribution** — `play` flavor is 100% offline with zero network permissions; `github` flavor adds an optional direct [GitHub Releases](https://github.com/LoLyeah/Calarm/releases) update checker with SHA-256 verification.

## Building from Source

Requires **JDK 17** and **Android SDK (API 37)**.

```bash
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest assembleGithubDebug
```

- **`github`** (default) — Standalone APK with optional GitHub Releases update checker (`app/build/outputs/apk/github/debug/app-github-debug.apk`).
- **`play`** — Offline Google Play build with no `INTERNET` or install permissions.

<details>
<summary><strong>Signed Release Builds (GitHub APK &amp; Google Play AAB)</strong></summary>

1. Generate a persistent release keystore once (never commit it):
   ```bash
   keytool -genkeypair -v -keystore calarm-release.jks -alias calarm \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. Add a gitignored `keystore.properties` in the repo root (or export `CALARM_KEYSTORE_PATH`, `CALARM_KEYSTORE_PASSWORD`, `CALARM_KEY_ALIAS`, `CALARM_KEY_PASSWORD`):
   ```properties
   storeFile=calarm-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=calarm
   keyPassword=YOUR_KEY_PASSWORD
   ```
3. Build signed release artifacts:
   ```bash
   ./gradlew assembleGithubRelease bundlePlayRelease
   ```
4. For automated tag releases via [release.yml](.github/workflows/release.yml), configure the repository secrets `CALARM_RELEASE_KEYSTORE_BASE64`, `CALARM_KEYSTORE_PASSWORD`, `CALARM_KEY_ALIAS`, and `CALARM_KEY_PASSWORD`.

</details>

## Privacy & License

- Privacy Policy: [PRIVACY_POLICY.md](PRIVACY_POLICY.md)
- Play Store Checklist: [docs/PLAY_STORE_PUBLISHING.md](docs/PLAY_STORE_PUBLISHING.md)
- License: **GNU GPL v3.0** — see [LICENSE](LICENSE)

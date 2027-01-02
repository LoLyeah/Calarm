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
  <strong>Calarm</strong> is a free, open-source (<strong>GPL-3.0</strong>) Kotlin Android alarm &amp; reminder app built around <strong>reusable Day Templates</strong>, <strong>JSON &amp; XML import/export</strong>, <strong>vibrate-only tactile signatures</strong>, <strong>quick delay / cascade shifting</strong>, <strong>Bedside Nightstand OLED mode</strong>, and an <strong>adaptive Liquid Glass &times; Material 3 Expressive</strong> interface across phones, foldables, and tablets.
</p>

## Screenshots

<p align="center">
  <img src="docs/screenshots/today.jpg" alt="Today's Flow Timeline & 4-Tier Priority Cards" width="172" />
  <img src="docs/screenshots/templates.jpg" alt="Day Templates, AI Prompt & JSON/XML Import/Export" width="172" />
  <img src="docs/screenshots/calendar.jpg" alt="Template Calendar & Date Pinning" width="172" />
  <img src="docs/screenshots/ringing.jpg" alt="Full-Screen Liquid Glass Very High Anti-Ignore Ringing Screen" width="172" />
  <img src="docs/screenshots/settings.jpg" alt="4-Category Settings Hub with Live Search & Next Up Bar" width="172" />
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
- **Tap-Rhythm Vibration Studio & Tactile Signatures**:
  - 10 distinct presets grouped into **Subtle & Distinct** (*Soft Tap*, *Double Tap*, *Triple Tick*, *Dot-Dash*, *Breathing*, *Gentle Pulse*) and **Firm & Alarm** (*Heartbeat*, *Steady*, *Escalating*, *Urgent SOS*).
  - Continuous **Intensity (25%–100%)** and **Tempo (0.6×–1.6×)** sliders with live visual waveform preview and instant **Feel** haptic playback (with one-tap stop) across all 4 priority tiers.
  - **Buffered Tap-Rhythm Composer**: tap out your own 2–8 tap pocket signature with live beat-gap & waveform visualization, **Undo** / **Clear** controls, and full preservation in JSON & XML exports.
  - **Unified Silent Low-Tier Channel (`v2`)**: silences stock system notification sound/vibration on Low-priority reminders and pre-reminder nudges so Calarm's custom tactile patterns play cleanly without interference.
  - Per-item **Sound + Vibrate**, **Vibrate Only**, or **Sound Only**, plus gradual volume crescendo and configurable snooze.
- **Full-Screen Ringing, Bedside Nightstand OLED Mode & Dismissal Gates**:
  - **Bedside Nightstand OLED Mode**: one-tap pure-black dimmed overlay for dark bedrooms that automatically restores full brightness if a *Very High* priority alarm escalates.
  - **Expressive Dismissal Gates**: RTL-aware **Hold to Confirm** with glowing progress fill, animated chevron **Drag to Unlock**, and **Quick Math** keypad challenges, paired with the anti-ignore safety net.
  - Responsive ringing layouts tailored to portrait, landscape, and tablet screens.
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
  - Configurable visibility window (*Off*, *5m before*, *Pre-ring & Snooze*, *2h before*, *Always next*) plus a 1-tap **Test Capsule** preview in Settings.
- **Adaptive Liquid Glass × Material 3 Expressive UI & Custom Backdrops**:
  - Adapts across **phone portrait** (floating glass bottom dock), **phone landscape** (compact side dock), **foldables** (tabletop & vertical hinge posture awareness), and **medium / expanded tablets** (collapsible wide navigation rail with embedded *Next Up* bar, two-pane *Today* timeline, side-by-side *Template Inspector*, and categorized two-pane *Settings*).
  - Built with Jetpack Compose, **Material 3 Expressive** (`MaterialExpressiveTheme`, `MotionScheme.expressive()`, `MaterialShapes`, `SplitButtonLayout`, `ToggleButton`, `LinearWavyProgressIndicator`), **Material 3 Adaptive (`1.3.0`)**, **`androidx.graphics:graphics-shapes` (`1.1.0`)** priority emblems, and **Haze (`2.3.0` `haze-glass` + `hazeGlassContainer`)** with subtle animated ambient refraction glow overlays.
  - **Backdrop Studio** in Settings: choose **Material 3 Dynamic (Material You)**, **AMOLED Pure Black**, **Paper White (Light Liquid Glass)**, **5 Studio Gradients** (*Slate Mist*, *Nordic Dawn*, *Warm Dusk*, *Deep Forest*, *Oceanic*), **Template Tint**, or your own **Custom Wallpaper** with adjustable contrast scrim & automatic light/dark text polarity.
  - Configurable blur quality (*Liquid Glass*, *Soft Blur*, *Solid Material*).
- **Hardened Built-In GitHub Update Checker**:
  - Checks [GitHub Releases](https://github.com/LoLyeah/Calarm/releases) directly over HTTPS with zero tracking or third-party update SDKs, enforcing a trusted GitHub host & HTTPS redirect allowlist.
  - Optional daily auto-check on launch, manual **Check Now** in Settings, formatted Markdown release notes sheet, skip-version option, clean download cancel & retry, and automatic install resume after granting *Install unknown apps*.
  - Verifies downloaded APK integrity (ZIP header, matching `packageName`, and SHA-256 checksum when published) before launching the system installer.

## Building from Source
Requirements: **JDK 17** and **Android SDK (API 37)**.

Calarm defines two `distribution` product flavors:
- **`github`** (default) — standalone APK build with the optional GitHub Releases update checker (`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`play`** — 100% offline Google Play build (no `INTERNET`, no `REQUEST_INSTALL_PACKAGES`, in-app updater disabled).

```bash
./gradlew testGithubDebugUnitTest testPlayDebugUnitTest assembleGithubDebug
```

Debug APK output: `app/build/outputs/apk/github/debug/app-github-debug.apk`.

### Signed Release Builds (GitHub APK & Google Play AAB)
To guarantee smooth in-place upgrades across releases (instead of changing debug certificates), sign release builds with a single persistent keystore:

1. **Generate a release keystore once** (keep it private — never commit it to Git):
   ```bash
   keytool -genkeypair -v -keystore calarm-release.jks -alias calarm \
     -keyalg RSA -keysize 4096 -validity 10000
   ```
2. **Local signed builds**: create a gitignored `keystore.properties` in the repo root (or export `CALARM_KEYSTORE_PATH`, `CALARM_KEYSTORE_PASSWORD`, `CALARM_KEY_ALIAS`, `CALARM_KEY_PASSWORD`):
   ```properties
   storeFile=calarm-release.jks
   storePassword=YOUR_STORE_PASSWORD
   keyAlias=calarm
   keyPassword=YOUR_KEY_PASSWORD
   ```
   Then run:
   ```bash
   ./gradlew assembleGithubRelease bundlePlayRelease
   ```
   - Signed GitHub APK: `app/build/outputs/apk/github/release/app-github-release.apk` (`dev.calarm.app`)
   - Signed Google Play AAB: `app/build/outputs/bundle/playRelease/app-play-release.aab` (`dev.calarm.app`)
3. **GitHub Actions automated releases** ([release.yml](.github/workflows/release.yml)): add these 4 repository secrets under *Settings → Secrets and variables → Actions*:
   - `CALARM_RELEASE_KEYSTORE_BASE64` — `base64 -w 0 calarm-release.jks`
   - `CALARM_KEYSTORE_PASSWORD`
   - `CALARM_KEY_ALIAS`
   - `CALARM_KEY_PASSWORD`

   Pushing a `v*` tag (or running the **Signed Release (GitHub APK & Play AAB)** workflow manually) runs unit tests on both flavors, verifies Play manifest compliance, publishes `calarm-<tag>-release.apk` + `.sha256` to GitHub Releases, and uploads `calarm-<tag>-play-release.aab` as a workflow artifact.

See [docs/PLAY_STORE_PUBLISHING.md](docs/PLAY_STORE_PUBLISHING.md) for the complete Google Play submission checklist and [PRIVACY_POLICY.md](PRIVACY_POLICY.md) for the privacy policy.

## License
Calarm is free software licensed under the **GNU General Public License v3.0 (GPL-3.0)**. See [LICENSE](LICENSE) for full terms.

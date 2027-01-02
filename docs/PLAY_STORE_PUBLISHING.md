# Google Play Store Publishing Guide for Calarm

This guide walks you step-by-step from zero to publishing **Calarm** (`dev.calarm.app`) on Google Play, using the Play-compliant `play` Gradle flavor.

---

## 1. Prerequisites & Developer Account Setup

1. **Create a Google Play Console Account**
   - Go to [play.google.com/console](https://play.google.com/console) and pay the one-time **\$25 USD** registration fee.
   - Complete identity verification (government ID + address; organization accounts also require a D-U-N-S number and website).
   - **Important for personal accounts:** Google requires a **Closed Test with at least 12 opted-in testers continuously for 14 days** before you can apply for Production access. Plan to run a Closed Testing track first!

2. **Host the Privacy Policy**
   - Calarm already includes a clean HTML privacy policy at `docs/privacy-policy.html` (and Markdown at `PRIVACY_POLICY.md`).
   - **Fastest way to get a public HTTPS URL:**
     1. Push these changes to GitHub (`main` branch).
     2. In GitHub: **Settings → Pages → Build and deployment → Source: Deploy from a branch → Branch: `main`, Folder: `/docs` → Save**.
     3. Your privacy policy URL will be:
        `https://lolyeah.github.io/Calarm/privacy-policy.html`

---

## 2. Build the Signed Google Play App Bundle (`.aab`)

Calarm uses two Gradle flavors (`distribution` dimension):
- **`github`** — includes the GitHub Releases self-updater (`INTERNET`, `REQUEST_INSTALL_PACKAGES`).
- **`play`** — **100% offline**, strips `INTERNET` and `REQUEST_INSTALL_PACKAGES`, hides the in-app updater UI, and complies with all Google Play policies.

### Local Build (using your existing `keystore.properties` as the Play upload key)
```bash
./gradlew testPlayDebugUnitTest bundlePlayRelease
```
Output bundle:
```text
app/build/outputs/bundle/playRelease/app-play-release.aab
```

### CI Build (GitHub Actions)
Every `v*` tag push (or manual **Signed Release** workflow run) automatically:
1. Runs unit tests for both `github` and `play` flavors.
2. Verifies the `play` manifest contains zero `INTERNET` or `REQUEST_INSTALL_PACKAGES` permissions.
3. Publishes the signed `.apk` to GitHub Releases.
4. Uploads the signed `calarm-<tag>-play-release.aab` as a **GitHub Actions workflow artifact** for you to download and upload to Play Console.

> **Version bumps:** Every new upload to Play Console must increment `versionCode` in `app/build.gradle.kts`.

---

## 3. Create the App & Configure Play App Signing

1. In Play Console, click **Create app**:
   - **App name:** `Calarm` (or `Calarm: Day Template Alarms`)
   - **Default language:** English (United States)
   - **App or game:** App
   - **Free or paid:** Free
2. Under **Test and release → Setup → App signing**:
   - Keep the default **"Let Google manage and protect your app signing key"**.
   - When you upload your first `app-play-release.aab` (signed with your `keystore.properties` key), Google automatically registers that keystore as your **upload key** and signs end-user APKs with the Google-managed Play App Signing key.
   - Keep your `calarm-release.jks` keystore backed up securely!

---

## 4. Play Console Policy Declarations (Copy-Paste Ready)

Under **Policy and programs → App content**, complete every checklist item:

### A. Privacy Policy
- URL: `https://lolyeah.github.io/Calarm/privacy-policy.html`

### B. App Access
- Select: **"All functionality in my app is available without any access restrictions."** (No login required.)

### C. Ads
- Select: **"No, my app does not contain ads."**

### D. Content Rating (IARC)
- Category: **Utility, Productivity, Communication, or Other**
- Answer **No** to all violence, sexual content, profanity, controlled substances, user-generated sharing, location sharing, and digital purchases questions.

### E. Target Audience
- Recommended: **13–15, 16–17, and 18 and over** (avoiding under-13 avoids Families Policy review delays while keeping the app broadly available).

### F. Data Safety
Because the `play` flavor does not even declare `INTERNET`, you can answer:
- **Does your app collect or share any of the required user data types?** → **No**
- All templates, alarms, preferences, and wallpapers remain strictly local on the user's device.

### G. Exact Alarm Permission (`USE_EXACT_ALARM`)
Play Console will ask why Calarm declares `USE_EXACT_ALARM`:
- **Core functionality category:** **Alarm / Timer**
- **Justification:**
  > Calarm is a dedicated alarm clock and daily routine scheduler. Users build reusable Day Templates containing wake-up alarms and scheduled reminders that must ring at the exact user-specified minute, including across Doze mode and device idle periods. Inexact alarms would cause users to miss wake-up alarms and time-critical alerts.

### H. Full-Screen Intent (`USE_FULL_SCREEN_INTENT`)
- **Core functionality category:** **Alarm clock**
- **Justification:**
  > Calarm displays a full-screen ringing screen (`AlarmRingingActivity`) over the lock screen when a High or Very High priority alarm triggers, allowing users to view the alarm title, snooze, or complete a dismissal gate (Hold to Confirm, Drag to Unlock, Math Challenge, or Pattern Check) to stop the alarm.
- **Demo video:** Record a 15–30s screen recording (or phone-filming-phone clip) showing an alarm triggering on a locked screen and displaying the full-screen ringing UI, then dismissing it.

### I. Foreground Service Permissions (`mediaPlayback` & `systemExempted`)
You must declare both types used by `AlarmRingingService` and attach a short screen-recording URL (unlisted YouTube video works great):
- **`mediaPlayback` justification:**
  > Plays looping alarm audio (with gradual volume crescendo and optional audio escalation) while a High or Very High priority alarm is actively ringing, continuing reliably with the screen off until the user snoozes or dismisses the alarm.
- **`systemExempted` justification:**
  > Calarm is an alarm clock app with `USE_EXACT_ALARM`. `systemExempted` is used by `AlarmRingingService` to run persistent wake-up alerts—including Medium-priority and Vibrate-Only alarms that deliver continuous custom vibration signatures without audio playback—immediately upon exact-alarm firing until the user explicitly turns off or snoozes the alert.
- **Demo video tip:** Show (1) an audible High/Very High alarm ringing with the persistent alarm notification and dismissing it, and (2) a Vibrate-Only / Medium alert running its foreground notification until tapping "Turn Off".

---

## 5. Store Listing Copy & Graphic Assets

### Store Listing Text
- **App name (max 30 chars):** `Calarm: Day Template Alarms`
- **Short description (max 80 chars):**
  > Reusable day-template alarms, tactile vibration patterns & bedtime OLED mode.
- **Category:** Productivity (or Tools)
- **Full description:**
  > **Calarm** is a free, open-source, 100% offline Android alarm and routine reminder app built around **reusable Day Templates**.
  >
  > Instead of toggling dozens of individual alarms every night, bundle your alarms and reminders into routines like *Weekday Flow*, *Exam Day*, *Shift Work*, or *Weekend Recharge*—and let Calarm automatically activate the right schedule for each day.
  >
  > **Key Features**
  > • **Reusable Day Templates:** Group full-screen alarms and gentle reminders with Daily, Weekly, Specific Date, and stackable Overlay rules (`Specific Date > Weekly > Daily`).
  > • **Priority Tiers & Anti-Ignore Safety Net:** Choose from Low, Medium (persistent vibration), High (full-screen alarm), and Very High (escalating volume + dismissal gates + automatic safety-net re-triggers).
  > • **Dismissal Gates & Bedside OLED Mode:** Hold to Confirm, Drag to Unlock, Quick Math, and Pattern Check, plus a pure-black dimmed bedside overlay.
  > • **Tap-Rhythm Vibration Studio:** 10 distinct haptic presets with continuous intensity & tempo controls, plus a custom 2–8 tap rhythm composer for silent pocket alerts.
  > • **Quick Delay & Cascade Shift:** Delay a single alarm or shift the rest of today's routine forward together when your morning starts late.
  > • **Live Updates & Status Capsules:** Native Android 16+ Live Updates support for ongoing pre-ring and snooze countdowns.
  > • **JSON & XML Import/Export:** Back up or share entire Day Templates via local files, Share Sheet, or clipboard.
  > • **Adaptive Liquid Glass UI:** Tailored layouts for phones, foldables, and tablets with Material 3 Expressive styling, dynamic color, AMOLED black, studio gradients, and custom wallpapers.
  > • **Private by Design:** Zero ads, zero tracking, zero accounts, and zero internet permission.

### Required Store Graphics
- **App Icon:** `512 × 512 px` PNG (32-bit, no alpha transparency issues). You can render `docs/logo.svg` or export `docs/logo.png` at 512×512.
- **Feature Graphic:** `1024 × 500 px` PNG or JPEG (required for Play Store listing).
- **Phone Screenshots:** Minimum 2 (recommended 4–8), 16:9 or 9:16 portrait/landscape. You already have 4 in `docs/screenshots/` (`today.jpg`, `templates.jpg`, `calendar.jpg`, `ringing.jpg`).
- **Tablet Screenshots (Recommended):** Add 7-inch and 10-inch screenshots from an Android tablet emulator so Google Play highlights Calarm's adaptive two-pane tablet layout.

---

## 6. Release Rollout Checklist

1. Upload `app/build/outputs/bundle/playRelease/app-play-release.aab` to **Testing → Closed testing** (for personal accounts) or **Production** (for organization accounts).
2. Add your release notes (e.g., *"Initial Google Play release of Calarm v1.0.0 — 100% offline, reusable Day Templates, Tap-Rhythm Vibration Studio, Bedside OLED Mode, and Live Updates."*).
3. Submit for review under **Publishing overview**.
4. *(Personal accounts only)* Invite 12+ testers via email list or Google Group, have them opt in and keep the app installed for 14 continuous days, then click **Apply for access to production**.
5. Once approved, promote the Closed Testing release to **Production**!

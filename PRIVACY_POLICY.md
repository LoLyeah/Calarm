# Privacy Policy for Calarm

**Effective Date:** January 2, 2027  
**Application:** Calarm (`dev.calarm.app`)  
**Source Code:** https://github.com/LoLyeah/Calarm

## Overview

Calarm is a free, open-source (GPL-3.0) alarm and routine reminder app designed to work completely locally on your device. **We do not collect, store, transmit, sell, or share any personal or sensitive user data.**

## Data Collection & Storage

- **No Personal Data Collected:** Calarm does not require an account and does not collect names, email addresses, location data, contacts, device identifiers, usage analytics, or crash telemetry.
- **100% Local Storage:** All day templates, alarms, reminders, custom vibration patterns, snooze states, preferences, and optional custom backdrop wallpapers are stored exclusively in local storage on your device (Room database, DataStore preferences, and app-private storage).
- **Offline Play Store Build:** The Google Play Store edition of Calarm does not even request the `INTERNET` permission and cannot make any network connections.
- **GitHub Releases Edition (Optional Self-Updater):** If you installed the standalone GitHub edition, the optional built-in update checker connects directly over HTTPS to GitHub (`api.github.com` / `github.com`) solely to check for and download official releases. No tracking headers or user data are sent.

## Permissions Used & Why

Calarm requests only the Android permissions required for reliable alarm and reminder functionality:

- **Notifications (`POST_NOTIFICATIONS`) & Live Updates (`POST_PROMOTED_NOTIFICATIONS`):** To display ringing alarms, gentle reminders, pre-ring countdowns, and live status capsules.
- **Exact Alarms (`USE_EXACT_ALARM` / `SCHEDULE_EXACT_ALARM`):** To trigger scheduled alarms and reminders at the exact configured time, even when the device is idle.
- **Full-Screen Intent (`USE_FULL_SCREEN_INTENT`):** To display the full-screen ringing screen over the lock screen when a High or Very High priority alarm fires.
- **Foreground Services (`FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_MEDIA_PLAYBACK`, `FOREGROUND_SERVICE_SYSTEM_EXEMPTED`) & Wake Lock (`WAKE_LOCK`):** To reliably play alarm audio and persistent vibration until dismissed.
- **Vibration (`VIBRATE`):** To play custom tactile vibration signatures and haptic feedback.
- **Do Not Disturb Access (`ACCESS_NOTIFICATION_POLICY`, optional):** Only if you grant it, to allow Very High priority alerts to bypass Do Not Disturb.
- **Boot Completed (`RECEIVE_BOOT_COMPLETED`):** To automatically reschedule your alarms after a device reboot or time-zone change.
- **System Pickers (No Broad Storage Permissions):** When you import/export templates or pick a custom wallpaper or alarm sound, Calarm uses Android's built-in Storage Access Framework and Photo Picker. It only accesses the specific file you choose.

## Third-Party Services & Ads

Calarm contains **no advertisements**, **no third-party analytics SDKs**, **no ad networks**, and **no cloud sync services**.

## Data Deletion

Because all data lives solely on your device, you can delete all Calarm data at any time by clearing the app's storage in Android Settings or uninstalling the app.

## Children's Privacy

Calarm does not collect personal information from anyone, including children under the age of 13.

## Changes to This Policy

If this privacy policy changes in a future version, the updated policy will be posted in the Calarm repository and reflected in the effective date above.

## Contact

If you have questions about this Privacy Policy, please open an issue at https://github.com/LoLyeah/Calarm/issues or contact the developer via the email address listed on the Google Play Store listing.

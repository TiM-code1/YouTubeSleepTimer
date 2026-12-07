# YouTube Sleep Timer

A minimal Android app that opens a YouTube video from your favorite horror/creepy story channels, starts a 20-minute (configurable) timer, and shows a non-dismissable full-screen "Sleep now!" overlay when the timer expires. Designed for Xiaomi 14T (Android 14) with near-zero battery impact.

## Features

- **YouTuber list with profile pics**: MrCreeps, Lighthouse Horror, CreepsMcPasta, LetsRead, MrNightmare
- **Tap checkboxes** to select YouTubers — Start randomly picks from selected only (or all if none selected)
- **Start Now**: opens a video + starts a 20-min countdown
- **Schedule for Later**: pick a time to auto-start once
- **Schedules**: recurring schedules with day selection (all days or specific days), per-schedule timer/snooze settings
- **Snooze**: 5 or 10 min snooze buttons on the overlay + notification
- **Auto-pause**: best-effort media pause when timer fires
- **Non-dismissable overlay**: requires 3-second long-press to dismiss

## How it works

1. Select YouTubers (checkboxes) or leave blank for random from all
2. Set timer duration (default 20 min) and snooze duration (default 5 min)
3. Tap **Start Now** or **Schedule for Later** or **Add Schedule** for recurring
4. App opens a video search on that channel in YouTube/ReVanced and schedules an exact alarm
5. App closes — no background process during countdown (zero battery drain)
6. After timer fires: media pause attempt + full-screen overlay "Slaap nu! Put your phone down and charge it."
7. Snooze 5/10 min or long-press (3s) to dismiss

## Permissions

| Permission | Why |
|---|---|
| `INTERNET` | Fetch YouTuber profile pictures (oEmbed) |
| `SYSTEM_ALERT_WINDOW` | Draw full-screen overlay on top of YouTube |
| `SCHEDULE_EXACT_ALARM` | Precise timer (AlarmManager) |
| `FOREGROUND_SERVICE` | Keep overlay service alive |
| `POST_NOTIFICATIONS` | Foreground service notification with snooze actions (Android 13+) |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Prevent Xiaomi MIUI/HyperOS from killing the alarm |

## Building

Open in Android Studio → select **JBR-21** as Gradle JVM → **Build → Build APK(s)**.

Requirements: Android Studio, JDK 21, Android SDK Platform 34.

## Usage on Xiaomi 14T

1. Install the APK
2. Grant overlay permission: Settings → Apps → YouTube Sleep Timer → Display over other apps → Allow
3. Grant exact alarm permission: Settings → Apps → YouTube Sleep Timer → Alarms & reminders → Allow
4. Disable battery optimization: Settings → Apps → YouTube Sleep Timer → Battery saver → No restrictions
5. Open the app, select YouTubers, tap Start or Add Schedule

## Development rules

- **Always bump version** with every change: increment `versionCode` by 1 and `versionName` patch (e.g. 1.1 → 1.2) in `app/build.gradle.kts`, plus update the `vX.X` label in `activity_main.xml`.

## Technical details

- **Timer**: `AlarmManager.setExactAndAllowWhileIdle()` — no polling, no running service during countdown
- **Overlay**: `TYPE_APPLICATION_OVERLAY` full-screen, non-cancelable by back button
- **Dismiss**: long-press (3s) required
- **Snooze**: reschedules alarm for 5 or 10 minutes
- **Avatars**: fetched via unavatar.io (reliable YouTube avatar service)
- **Schedules**: stored in SharedPreferences as JSON, triggered via AlarmManager
- **Min SDK**: 26 (Android 8.0) | **Target SDK**: 34 (Android 14)
- **Language**: Kotlin
- **Version**: v1.2
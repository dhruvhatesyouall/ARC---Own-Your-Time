# ARC — Own Your Time

ARC is an Android app that helps you understand your screen time, reduce distractions, and make time for what matters to you.

## Features

- **Screen-time dashboard** — See daily screen time, app-by-app usage, and usage history.
- **Statistics** — Review your seven-day activity and Focus trends, most-used apps, and completed sessions.
- **Focus timer** — Start a preset or custom session, choose from nine timer backgrounds, and add an optional title or notes when the session ends.
- **Block now** — Restrict selected apps until you turn blocking off.
- **Scheduled blocking** — Restrict selected apps on chosen days and times, including overnight windows.
- **Daily app limits** — Set a separate daily usage budget for each app. ARC restricts the app when its observed usage reaches the limit. Budgets reset at local midnight.
- **Temporary access** — When ARC blocks an app, you can allow access for 1, 5, or 10 minutes.
- **Appearance** — Switch between a screen-time-driven background and a fixed dark mode.
- **Update checks** — ARC can show a notice on Home when a newer stable GitHub release is available. You can also check manually in Settings.

## Installation

1. Open [GitHub Releases](https://github.com/dhruvhatesyouall/ARC---Own-Your-Time/releases).
2. Download the APK attached to the release you want to install.
3. Open the APK on your Android device and follow the installation prompts.

## Privacy and permissions

ARC stores usage and Focus data locally on your device. It uses internet access to check GitHub for updates.

Focus restrictions use **Usage Access** to identify the app in the foreground, **Display over other apps** to show the blocking screen, and **notifications** to keep monitoring visible and give you a way to stop it. Focus works without Accessibility access. The separate Gentle reminders feature uses Accessibility only if you enable it.

Schedules and daily limits are saved locally. After a reboot or if Android stops ARC’s monitoring service, reopen Focus Mode and turn monitoring back on.

## Built with

Kotlin, Jetpack Compose, Room, Hilt, and Android’s UsageStatsManager.

## Status

ARC is under active development. Report bugs or share feedback through [GitHub Issues](https://github.com/dhruvhatesyouall/ARC---Own-Your-Time/issues).

## Credits

Created by [dhruvhatesyouall](https://github.com/dhruvhatesyouall).

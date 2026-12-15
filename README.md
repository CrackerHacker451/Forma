# FORMA — Personal self-care companion

A native, offline-first Android project written in Java. The default training mode is home/no equipment. No photos, personal identifiers, or measurements from the original chat are embedded in the project. The grooming recommendations and wellness routine are adapted from the user's requested plan.

## Features
- Today: 90-day journey, dated daily habit checklist and daily movement plan.
- Train: home and gym schedules, per-exercise completion saved by date, active recovery.
- Care: skincare, grooming, hair, colour palette, style, mobility and nutrition guidance.
- Progress: 7-day habit chart, daily notes with recent history, optional private starting/recent photo comparison.
- Profile: optional name and weight, opt-in adult protein estimate, local data deletion.
- Offline, no Internet permission, no accounts, no ads, Android backup disabled. Photo copies are resized and saved to internal app storage.

## Open in Android Studio
1. Extract this archive and open the `FormaAndroid` folder (the one containing `settings.gradle`).
2. Install Android SDK Platform 35 and SDK Build Tools 35.0.0 with SDK Manager. Use JDK 17 for Gradle.
3. This archive does not contain a Gradle wrapper JAR or a Gradle distribution. Install/extract Gradle 8.9 from https://gradle.org/releases/ and select it as the local Gradle distribution under Settings > Build, Execution, Deployment > Build Tools > Gradle. Alternatively, with Gradle 8.9 on your PATH, run `gradle wrapper --gradle-version 8.9` at the project root to generate the official wrapper, then sync.
4. Sync Gradle, select a connected Android phone (Android 8.0+) or an emulator, and click Run.
5. Build a debug APK from the IDE's Build menu, or run `gradle :app:assembleDebug` (or `./gradlew :app:assembleDebug` after generating the wrapper). APK: `app/build/outputs/apk/debug/app-debug.apk`.

The initial Gradle sync requires internet to download the Android build tools and plugin. The installed application itself does not need internet.

## Optional GitHub build
The archive contains a GitHub Actions workflow. If you upload the source into a repository with Actions enabled, it will install SDK 35, run the plan logic test, build a debug APK, and upload it as a downloadable artifact if successful. Check the Actions tab for the actual build status.

## Verification and limitations
- Pure Java tests passed for the protein calculation, journey day boundaries, and both weekly exercise plans.
- The Android SDK and Gradle are absent in the authoring environment. Android compilation, lint, installation and device interaction are not verified. No APK is included.
- Before distributing, verify all tabs, habit persistence across relaunch and midnight, training mode switching, photo import/replacement/deletion, keyboard insets, reflection history and data deletion on at least Android 8 and Android 15 devices/emulators.
- No automated photo analysis, cloud AI, or medical diagnosis. Guidance is curated; appearance changes are not guaranteed. No face/body scores, or required weight tracking.

## Tech
AGP 8.7.3, Gradle 8.9, Java 17, min SDK 26, target SDK 35. Compatibility: https://developer.android.com/build/releases/agp-8-7-0-release-notes

## Version 2.0
- Profile > Smart reminders: opt in to morning, movement, evening and Sunday reflection prompts. Set each local time, test notifications, and disable individual reminders. Android 13+ requires notification permission. Inexact alarms may be delayed by the OS; reboot, app replacement and clock/timezone changes trigger rescheduling. Force stop blocks alarms until the app is reopened.
- Today: rule-based next step and optional energy check-in; no AI or appearance scoring.
- Custom hydration tracking goal, improved hydration checklist synchronization, and corrected local storage privacy language.
- CI compiles pure Java plan and scheduling tests without Android classes. The Android app still needs actual device testing.
- Manual checks: permission allow/deny, channel disabled, scheduled prompt with app closed, notification tap, completed habit suppression, disable/re-enable, reboot and time change, hydration goal, check-in, data clear and upgrade from 1.x.

## Study-first planner
- Study opens on a normal launch. Subject cards contain ready-to-use topic checklists, revision progress and marks. Coverage labels distinguish the available teaching lists from a confirmed complete final-exam syllabus.
- No syllabus or dates need to be typed. An optional locally imported JSON plan supplies provisional dates and marks. Imports only fill blank date and mark fields; matching course IDs preserve legacy checklist progress and custom topics. No personal study plan is embedded or uploaded.
- Budget is no longer available in navigation. Existing locally stored values are not erased. Project notes remain under Today > Project notes; prior wellness screens and reminder destinations still work.

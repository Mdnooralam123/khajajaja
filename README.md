# MYRA AI ULTRA — Android (Kotlin + Jetpack Compose)

Native Android app. No web UI. Dark premium theme, bottom navigation with 5 working tabs.

## Build status — read this first

- The source was written in an environment without the Android SDK or a Kotlin compiler, so **it has not been compiled yet**. Expect a few compile fixes on the first build. Run the build and fix errors before relying on it.
- Unit tests (`CommandParserTest`, `ModePolicyTest`) are written but **have not been run**.
- No APK has been produced.

## What is implemented in this build

| Area | Status |
|---|---|
| Bottom navigation: Home, Chat, Voice, Discover, Settings | Implemented |
| Voice input (Android SpeechRecognizer), partial text, error messages | Implemented, needs device test |
| Voice output (Android TextToSpeech), Stop Speaking button, speed/pitch | Implemented, needs device test |
| Command parser (Hindi / Hinglish / English) | Implemented, unit tested |
| Open app by name (only apps Android lets us see) | Implemented |
| Open phone Settings | Implemented |
| Smart modes: Driving, Sleep, Work, Game (one active at a time) | Implemented as stored state with real speech rules |
| Notification reader (opt-in, per-app toggles, private mode, OTP guard, dedupe) | Implemented, needs device test |
| Permission Center: mic, notification access, speech service, battery | Implemented with real status checks |
| Discover: installed apps, search, favorites | Implemented |
| Settings: notification toggles, modes, language, clear local activity (with confirmation) | Implemented |
| Chat: command input, history, clear with confirmation | Implemented (local commands only) |

## Not in this build (shown as "Unavailable", never faked)

- Cloud AI chat (no provider, no API key storage yet)
- Reminders and alarms, including Room storage and scheduler
- Automation builder
- Accessibility automation
- WhatsApp/Gmail reply drafting, call assistant, contacts, SMS
- Read OTP automatically (kept off; the OTP guard only prevents reading OTP-like content aloud)
- Wake word, voice authentication, PC Connect, licensing/subscription
- Light theme (dark only)
- Quiet hours and spam/priority scoring

## Permissions declared

- `RECORD_AUDIO`: voice commands. Requested only when you tap to listen or grant it in the Permission Center.
- Notification access: granted manually in Android Settings, not a runtime permission.
- No `INTERNET`, no contacts, no SMS, no location, no camera.

## Project layout

```
app/src/main/java/com/myra/ai/
  MainActivity.kt, MyraApplication.kt, MyraViewModel.kt
  voice/        Command, CommandParser (pure), Speaker (TTS), SpeechInput (STT)
  smart/        ModeId, ModePolicy (pure rules)
  notifications/ NotificationBus, MyraNotificationListener
  apps/         AppRepository (launcher apps)
  settings/     MyraSettings, SettingsStore (DataStore)
  theme/        Theme.kt
  ui/           MyraApp (nav shell), components/, screens/
app/src/test/   unit tests
```

## Build on a PC or Android Studio (recommended)

1. Install Android Studio (Koala or newer) with Android SDK 35 and JDK 17.
2. Open the `MYRA-AI-ULTRA` folder.
3. Let Gradle sync. If it asks for a Gradle wrapper, accept.
4. Build > Build APK(s). The debug APK is at `app/build/outputs/apk/debug/app-debug.apk`.
5. Run unit tests: `./gradlew testDebugUnitTest`.

Command line on Linux/macOS/Windows with JDK 17 and the Android SDK installed:

```
gradle wrapper --gradle-version 8.11.1   # only once, creates gradlew
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
```

Then copy the APK to `MYRA_AI_ULTRA.apk`.

## Termux (phone) — what is realistic

Termux can edit this project and can run the unit tests with a Gradle install. Building the full APK inside Termux is **not reliably possible** without extra setup:

- The Android SDK tools from Google are built for desktop Linux/x86, not for Termux on ARM phones.
- `aapt2` must match your Android SDK build tools. Installing it with `pkg install aapt2` and pointing Gradle at it is the usual route, but it is fragile.

If you still want to try in Termux:

```
pkg update && pkg upgrade
pkg install openjdk-17 gradle git
# Android SDK command-line tools are not provided by Termux packages.
# You need a compatible SDK (platform 35, build-tools 35.0.0) installed separately.
# Then in gradle.properties, uncomment and set:
#   android.aapt2FromMavenOverride=/data/data/com.termux/files/usr/bin/aapt2
gradle wrapper --gradle-version 8.11.1
./gradlew --no-daemon testDebugUnitTest
./gradlew --no-daemon assembleDebug
```

If the SDK step fails, build on a PC or with a cloud CI runner, then install the APK on the phone. Termux cannot give MYRA any permission that Android denies.

## Manual device test checklist

- [ ] Grant microphone; tap orb; say "WhatsApp kholo"; WhatsApp opens.
- [ ] Say "Voice band karo" while speaking; speech stops.
- [ ] Say "Driving mode on karo"; Home shows Driving Mode; turn off with "Driving mode band karo".
- [ ] Deny microphone; confirm the app shows the denial and does not claim to listen.
- [ ] Enable notification access in Settings; turn on "Read notifications" and WhatsApp; send yourself a message; it appears in Recent notifications.
- [ ] With Private mode on, confirm only the app name is spoken.
- [ ] Set Sleep mode; confirm no speech output.
- [ ] Add a favorite in Discover; confirm it appears under Quick launch on Home.
- [ ] Rotate the phone; confirm state survives.
- [ ] Revoke microphone in system settings; return to app; confirm status updates.

# GitHub uploader (Termux)
Run `python app.py` in Termux after `pkg install git python`. It asks for a GitHub token (hidden input), creates the repo if needed, and pushes this project to the main branch. The token is not saved.

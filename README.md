# Volume Bar — Floating Media Volume Controller

A native Android application that displays a slim, draggable floating bar above
all other apps. Dragging the bar up/down adjusts media volume in real time.

## Requirements

- Android 8.0 (API 26) or higher
- Android Studio Hedgehog (2023.1.1) or newer
- JDK 17+

## Building

1. Open Android Studio → **File → Open** → select the `android-volume-bar` folder.
2. Android Studio will prompt you to download the Gradle wrapper JAR and sync — click **OK / Trust Project**.
   (The `gradle-wrapper.jar` binary is not committed to the repo; Android Studio fetches it automatically on first open.)
3. Wait for Gradle sync to finish (internet required the first time to download dependencies).
4. Connect an Android device or start an emulator.
5. Click **Run ▶** (or `Shift+F10`).

To build a release APK:

```
./gradlew assembleRelease
```

The unsigned APK will be at `app/build/outputs/apk/release/app-release-unsigned.apk`.

## Permissions required

| Permission | Reason |
|---|---|
| `SYSTEM_ALERT_WINDOW` | Draw the floating bar above other apps |
| `FOREGROUND_SERVICE` | Keep the service alive |
| `POST_NOTIFICATIONS` | Show the persistent notification |
| `VIBRATE` | Haptic feedback at min/max volume |
| `RECEIVE_BOOT_COMPLETED` | Auto-start on reboot |

## Architecture — MVVM

```
com.example.volumebar/
├── MainActivity.kt          ← View layer (observes LiveData, dispatches events)
├── viewmodel/
│   └── MainViewModel.kt     ← ViewModel (LiveData, business logic, writes prefs)
├── service/
│   └── FloatingBarService.kt ← Foreground Service (owns the overlay lifetime)
├── overlay/
│   └── FloatingBarView.kt   ← Custom View (drag, volume, edge snap)
├── receiver/
│   └── BootReceiver.kt      ← BroadcastReceiver (auto-start after reboot)
└── util/
    └── PreferencesManager.kt ← SharedPreferences wrapper (single source of truth)
```

## Features

- **Floating bar** — thin, rounded, semi-transparent; always on top
- **Edge snapping** — bar snaps to left or right screen edge on release
- **Volume control** — drag up = louder, drag down = quieter (AudioManager)
- **Haptic feedback** — 40 ms vibration when hitting min or max volume
- **Foreground service** — survives app switches and screen-off
- **Notification** — persistent "Stop Floating Bar" action button
- **Settings** — transparency, height, width, colour, start-on-boot
- **Persistence** — all settings saved in SharedPreferences, restored on restart
- **Material Design 3** — light + dark theme support

## Customisation

All user-facing settings are in `PreferencesManager.kt`. Default values:

| Setting | Default |
|---|---|
| Alpha | 178 (≈ 70 % opaque) |
| Height | 120 dp |
| Width | 8 dp |
| Colour | #6200EE (Material purple) |
| Start on boot | Off |

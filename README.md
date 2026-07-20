# Automatic Recorder (Android, Kotlin)

An open, **consent-based** screen + microphone recorder that can auto-start when
a call is detected. It is built entirely on **documented Android APIs** and does
**not** bypass any security, privacy protection, or recording indicator.

> ⚠️ **Legal note:** Recording calls or people may require the consent of
> everyone involved depending on your country/state. This app always shows the
> system recording indicator; you are responsible for using it lawfully.

---

## What it does

- **Screen recording** via `MediaProjection` → `MediaRecorder`, saved as MP4.
- **Microphone capture** (optional) mixed into the recording.
- **Auto-start on call detection**, when enabled:
  - Native phone calls via the `PHONE_STATE` broadcast (`READ_PHONE_STATE`).
  - VoIP apps (WhatsApp, WhatsApp Business, Instagram, Messenger, Telegram,
    Google Meet, Zoom, Teams, Signal, Skype) via an opt-in
    `NotificationListenerService`, with an optional `AccessibilityService` for
    apps whose notifications are inconsistent.
- **Foreground service** with a persistent, non-dismissable notification while
  recording (Android requirement + honest signal).
- **Gallery** (Room-backed) with thumbnail, date/time, duration, size, source,
  resolution; play (ExoPlayer/Media3), rename, delete, share, search, sort,
  multi-select.
- **Dashboard** with today's count, storage used, live recording status, and
  permission status.
- **Settings**: auto-record master + per-source toggles, mic on/off, resolution
  (480p/720p/1080p), bitrate, storage cap, auto-delete oldest, theme, dynamic
  color.
- **Permissions screen** that explains and links to each grant.
- **Activity & logs** screen with in-app log buffer and export.

## What it deliberately does NOT do

These are hard platform limits, respected on purpose:

1. **No hiding the recording indicator.** Android draws the status-bar icon and
   the mic/camera dots; the app cannot and does not suppress them.
2. **No silent capture.** Screen capture always goes through Android's own
   `MediaProjection` consent dialog, shown each session.
3. **No far-end audio interception.** On Android 10+ a third-party app cannot
   read another VoIP app's remote audio stream. Recordings contain the on-screen
   video and the local mic only. This is surfaced to the user in the UI.
4. **No root, hidden APIs, or permission bypasses** anywhere.

---

## Tech stack

Kotlin · Jetpack Compose (Material 3) · MVVM · Coroutines/StateFlow · Hilt ·
Room · DataStore · MediaProjection/MediaRecorder · Media3 ExoPlayer ·
Foreground Service · NotificationListenerService · AccessibilityService (opt-in).

- **minSdk** 29 (Android 10) · **targetSdk/compileSdk** 35

## Project structure

```
app/src/main/java/com/autorecorder/app/
├── AutoRecorderApp.kt            # Application + notification channels
├── di/                           # Hilt modules (Room/DAOs)
├── model/                        # CallSource, RecordingResolution, RecordingState
├── database/                     # Room entities, DAOs, database
├── repository/                   # RecordingRepository, SettingsRepository (DataStore)
├── recorder/                     # ScreenRecorder, ProjectionRequestActivity, token
├── service/                      # RecordingService (foreground)
├── detection/                    # PhoneStateReceiver, NotificationListener,
│                                 #   AccessibilityService, BootReceiver, Coordinator
├── util/                         # MediaUtils, PermissionUtils, AppLog
└── ui/                           # Compose screens + ViewModels
    ├── home/  gallery/  player/  settings/  permissions/  logs/
    ├── theme/  navigation/  components/
    └── MainActivity, AppScaffold, MainViewModel
```

## Build & run

1. Open the project folder in **Android Studio** (latest stable). Let it sync;
   Android Studio will generate the Gradle wrapper JAR automatically if missing.
   (Or from a terminal with Gradle installed: `gradle wrapper` then
   `./gradlew assembleDebug`.)
2. Connect a device running **Android 10+** (real device recommended — screen
   capture and call detection are unreliable on emulators).
3. Run the `app` configuration.
4. On first launch, open **Permissions** and grant: Microphone, Notifications,
   Phone state, and (for VoIP apps) Notification access. Accessibility is
   optional.
5. Toggle **Auto-record** on the Home screen and enable the sources you want,
   or use **Quick record** to capture the screen manually.

When recording starts, Android shows its **consent dialog** (once per session)
and the **recording notification/indicator** stays visible the whole time.

## Implementation phases (as built)

1. Project setup ✔  2. Manual screen recording ✔  3. Gallery ✔  4. Settings ✔
5. Phone-call detection ✔  6. Notification-based app-call detection ✔
7. Accessibility-based detection (opt-in) ✔  8. Testing — see notes below.

## Testing notes

- Verify on a physical device; grant permissions from the in-app Permissions
  screen.
- Detection reliability varies per app and per OS version; if a VoIP app isn't
  detected, use Quick Record. This is a documented platform limitation, not a
  bug to "fix" by bypassing anything.
- The storage cap and auto-delete are enforced after each recording finalizes.

## License / responsibility

Use responsibly and legally. The author of the deployment is responsible for
obtaining any consent required in their jurisdiction.

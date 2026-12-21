# VELORA Dynamic Island Overlay

## Scope

An optional, user-enabled floating music surface for Android. It appears above other apps while VELORA is playing or holding a resumable media item, and returns to the normal in-app player when VELORA is foregrounded.

This is an overlay presentation of the existing playback session. It does not create a second player, audio engine, notification channel, or foreground service.

## Architecture

- `PlaybackService` remains the sole owner of ExoPlayer and the Media3 media session.
- `DynamicIslandOverlayController` creates a Media3 `MediaController` for that existing session.
- `DynamicIslandOverlay` owns only a `TYPE_APPLICATION_OVERLAY` window and a small native View hierarchy.
- `MainActivity.onUserLeaveHint()` requests display when the setting is enabled; `onResume()` removes it.
- The user setting is persisted in `AppSettings.dynamicIslandEnabled` and defaults to off.
- The setting opens Android's special overlay-permission screen only after the user explicitly enables the feature.
- The native MediaSession notification and lock-screen controls remain unchanged.

## Interaction

- Compact pill: album artwork, track title, artist, and play/pause.
- Tap the compact pill to expand.
- Swipe down on the header to expand; swipe up to collapse.
- Expanded panel: previous, progress indicator, next, and an explicit collapse control for accessibility.
- Tap the expanded header to return to VELORA.
- Playback state and metadata are read from Media3; controls are sent to the same session.

## Performance and lifecycle decisions

- No audio processing, waveform rendering, blur, canvas, or continuous animation is added.
- Artwork bytes are decoded to a small sampled bitmap rather than retaining a full-resolution cover in the overlay.
- Position updates run only while expanded, at a 750 ms interval; the compact state has no polling loop. Expansion uses a short scale transition and respects VELORA's reduce-animation setting.
- The media controller and overlay window are released when the app returns to foreground, playback ends, or no active media item exists. This avoids keeping the playback service bound just for a hidden overlay.
- The overlay is not a foreground service. It relies on the existing media-playback service and does not start a new foreground service from the background.
- The panel width is capped by available display width with side margins.

## Platform and permission notes

- Minimum app API is 26, which supports `TYPE_APPLICATION_OVERLAY`.
- `SYSTEM_ALERT_WINDOW` is a special access permission. It is declared in the manifest but is not requested at install time; the user must enable it from the feature's settings row.
- Android 15 narrows the exemption for starting foreground services from the background when an app has overlay permission. This implementation does not use the overlay permission as a reason to start another foreground service.
- OEM power management, user permission revocation, screen cutouts, and vendor-specific overlay restrictions can still affect availability. The standard MediaSession notification remains the fallback.
- Overlay permission and availability must never be represented as guaranteed on every Android device.

## Verification status

Source changes are isolated on `feat/velora-dynamic-island-overlay`. A full Gradle build, instrumentation run, emulator/device interaction test, low-memory test, and OEM-specific test have **not** been run in this environment. Do not mark this feature production-certified until the matrix below passes.

## Required test matrix

1. Permission denied, granted, revoked while overlay is visible, and granted again.
2. Home gesture, app switcher, switching to another app, and returning to VELORA.
3. Playing, buffering, paused, next/previous, track transition, queue end, stop, and service recreation.
4. Rapid repeated leave/return cycles; verify no duplicate windows, leaked MediaControllers, or stale artwork.
5. Compact state does not schedule a progress loop; expanded state stops its loop after collapse or dismissal.
6. Small display width, large font scale, portrait/landscape, display cutout, gesture navigation, and three-button navigation.
7. Android API 26, 29, 31, 34, 35, and 36; at least one Samsung One UI device and one near-stock Android device.
8. Low-RAM device and battery-saver mode; verify playback audio is unaffected and overlay failures fail closed.
9. Native media notification, lock-screen controls, Bluetooth/headset controls, Android Auto, and casting remain unaffected.
10. TalkBack labels and touch targets for every control.

## Acceptance gates

- No crash or leaked overlay window across the permission/lifecycle matrix.
- No additional audio player or change to the playback pipeline.
- No audible interruption, buffer underrun, or regression in track transitions attributable to the overlay.
- Overlay is absent when disabled, permission is missing, or no active media item exists.
- Existing notification and lock-screen controls continue to work.

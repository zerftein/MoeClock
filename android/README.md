# MoeClock for Android

Experimental Android port of [MoeClock](../README.md) — a clock assembled from
animated pixel-art GIF digits, as a **home screen widget**.

This lives on the `android` branch, next to the GNOME extension (`main`) and the
Windows port (`win`), the same way `win` does. All three share the same digit
artwork under [`assets/`](../assets).

## How it works

```
launcher home screen
   AppWidget (RemoteViews)          ← digits painted by the service
        ▲
        │ updateAppWidget (only when a frame/second changes)
   AnimationService (foreground)
        │ per-digit frame timing from digits.json
        ▼
   assets/frames/<digit>/<frame>.png
```

- **No runtime GIF decoding.** Android decodes PNG natively, so the port reuses
  the pre-extracted frames from the repository (`assets/frames`) and the delays
  in `assets/digits.json` — exactly the assets the GNOME extension uses.
- **Per-digit animation.** Like the GNOME `GLib.timeout_add` loop, every digit
  advances its own frames with the delays baked into its GIF and restarts at
  frame 0 when its value changes. The service wakes up exactly when the next
  frame (or the next whole second) is due instead of polling.
- **Foreground service.** Animation is driven by a foreground service
  (`specialUse` type) so the system does not kill it while the home screen is
  visible. It pauses while the screen is off to save battery, and resumes on
  `SCREEN_ON`.
- **Colon.** Drawn as a generated PNG (`res/drawable-nodpi/colon.png`) sized to
  the exact colon/digit aspect so the dots stay round, and dimmed on odd seconds
  when *blink colon* is enabled, mirroring the GNOME `Colon` actor. The widget
  layout has one colon between hours/minutes and a second one before the seconds
  when *show seconds* is on.
- **Backdrop.** A translucent rounded panel sits behind the clock (toggle
  *Show a backdrop behind the clock* in the settings), like the GNOME flat
  backdrop. It can be turned off for a bare clock on the wallpaper.

## Build

Requirements:

- **JDK 17+** (this was built with OpenJDK 25)
- **Android SDK** with platform 36 and build-tools 36
- The Gradle wrapper downloads Gradle 9.9.4 itself

```sh
# Point Gradle at your SDK (or set ANDROID_HOME / create local.properties).
export ANDROID_HOME=/path/to/android-sdk
./gradlew assembleDebug
```

The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

`local.properties` (with `sdk.dir=...`) is machine specific and git-ignored.

### Install

```sh
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

Or copy the APK to the phone and open it (allow install from unknown sources).

## Use

1. Long-press the home screen → **Widgets** → **MoeClock**.
2. A settings screen opens (show seconds / blink colon). Tap **OK**.
3. The widget starts animating. Tapping the app icon opens the same settings.

The settings screen is what starts the animation service. On Android 12+ a
foreground service cannot be started from the background, so opening the
widget configuration (which the user does explicitly) is the reliable trigger.
The widget never shows a blank frame: before the service paints its first
animated frame, the layout already shows a static time.

## Tests

The frame timing lives in `AnimationTimeline`, a plain Java class with no
Android dependencies, so it is unit-tested on the build machine:

```sh
./gradlew testDebugUnitTest
```

`AnimationTimelineTest` checks that:

- frames advance on exactly the GIF delay boundaries (digit `0`: 0, 500, 700,
  800, 900, 1100, 1600, 1800, 1900, 2000, 2200 ms …),
- changing a digit restarts that slot at frame 0,
- frame indices always stay inside the digit's frame count.

## Status

- ✅ Builds a signed-debug APK, asset/manifest wiring verified with `aapt2`.
- ✅ Frame-timing unit tests pass.
- ⚠️ **Not yet run on a physical device or emulator** (none available on the
  build machine). The remaining check is visual: add the widget, confirm the
  digits animate smoothly and never blink to an empty frame, and that the colon
  dims on odd seconds. Feedback welcome in the issue tracker.

## Differences from the GNOME version

The GNOME extension also supports free dragging, a flat backdrop, date/second
layout tweaks and a colon that is drawn as a vector actor. The Android widget
is limited by `RemoteViews` (no custom drawing, no free positioning): the
system places it on the launcher grid, and the colon is a bitmap. Everything
else — the artwork, the per-digit timing and the blink behaviour — is the same.

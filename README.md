# MoeClock

A desktop clock widget for GNOME Shell 50. The time is built from animated
GIF digits `0.gif`–`9.gif`.

The source GIFs are bundled with the extension (`assets/source`). Digits are
pre-rendered into PNG frames (`assets/frames`), and frame timings are stored in
`assets/digits.json`. This means the animation does not depend on GNOME Shell's
GIF decoder and plays back with the original delays.

## Installation

```sh
git clone https://github.com/zerftein/MoeClock.git \
  ~/.local/share/gnome-shell/extensions/moeclock@zerftein.github.io
gnome-extensions enable moeclock@zerftein.github.io
```

If GNOME Shell does not pick up the extension right away, restart the session
(on Wayland, log out and log back in).

## Settings

```sh
gnome-extensions prefs moeclock@zerftein.github.io
```

You can change the scale, show or hide seconds/date, toggle the blinking colon,
enable the backdrop, and choose the time format (system / 24-hour / 12-hour).

The widget can be dragged freely around the desktop with the mouse — its
position is saved automatically. The "Reset position" button in the settings
returns the clock to the center of the screen.

By default the widget sits in the center of the primary monitor and shows hours
and minutes with the date below. Seconds are disabled.

## Building

Dependencies: `gnome-shell` (for `gnome-extensions` and
`glib-compile-schemas`) and Python 3 with Pillow to rebuild frames.

```sh
# 1. Rebuild frames from GIFs (only needed if assets/source changed)
python3 tools/build_assets.py

# 2. Compile the settings schema
glib-compile-schemas schemas

# 3. Build the extension zip package
gnome-extensions pack --force \
  --schema=schemas/org.gnome.shell.extensions.moeclock.gschema.xml \
  --extra-source=assets \
  --out-dir=. .

# 4. Install the package
gnome-extensions install --force \
  moeclock@zerftein.github.io.shell-extension.zip
```

Or the same steps via the Makefile:

```sh
make assets   # rebuild frames
make pack     # schema + zip package
make install  # install the zip
```

## Updating frames

If the source GIF files change, replace `assets/source/0.gif`–`9.gif` and
rebuild the frames:

```sh
python3 tools/build_assets.py
```

The script reads `assets/source` (or a path passed as an argument) and
regenerates `assets/frames` and `assets/digits.json`.

## Technical details

- The extension adds its actor to `Main.layoutManager._backgroundGroup`, so the
  widget stays above the wallpaper but below application windows.
- Frames are loaded into `St.ImageContent` (Cogl textures), not redrawn through
  Cairo on every frame. This is cheap and gives crisp scaling with the
  `NEAREST` filter.
- The clock timer updates the digits once per second; each digit plays its own
  frame loop with its own delays.
- When the extension is disabled, all actors, timers and settings are released.

## Windows port

An experimental Windows port (C# + WPF) lives in the
[`win`](https://github.com/zerftein/MoeClock/tree/win) branch.

## Android port

An experimental Android port (home screen widget) lives in the
[`android`](https://github.com/zerftein/MoeClock/tree/android) branch. It reuses
the same pre-extracted frames and per-digit timing, and is built with the Gradle
wrapper in [`android/`](android/). See
[`android/README.md`](android/README.md) for build and install steps.

## License

GPL-2.0-or-later. See `LICENSE`.

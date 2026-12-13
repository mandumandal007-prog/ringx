# RINGX

A floating button and ring design studio for Android.

RINGX is a visual customisation app: you design a floating button and up to three rings around it,
and RINGX draws them over your home screen and other apps. It is **not** a game tool. There is no
aiming, firing, recoil, touch injection, auto-click or game automation of any kind.

## What is built (Stage 1)

- **Home dashboard** - live preview of the current look, overlay status, one button to start or stop
  the floating button.
- **Floating overlay button** - circular, square, rounded or custom polygon shape, size, opacity,
  border width, glow, shadow, icon rotation, 11 icons, colours, draggable, lock / unlock,
  snap to screen edge, position remembered across restarts.
- **Ring designer** - three layers, each with solid / dashed / dotted / neon / gradient / pulse style,
  thickness, distance from the button, rotation speed, opacity, dash length and gap, colours,
  plus a global animation speed. Live preview updates as you move the sliders.
- **Presets** - save the current button + rings as a named look, load, rename, delete, favourite.
- **Settings** - every feature has its own switch or slider: rings on the button, snap to edge,
  animations, haptics, notification, ring animation speed, overlay permission, reset button position.
- **Overlay gestures** - tap opens RINGX, double tap locks / unlocks the button position,
  long press shows or hides the rings.

- **Drawing Studio** - draw a button icon with your finger, brush colours and sizes, eraser, undo,
  clear, then use the drawing as the floating button icon.
- **Animation Studio** - motion presets per ring (still, slow spin, fast spin, pulse, spin + pulse),
  direction, spin speed, pulse, opacity and a global animation speed.
- **Import / Export** - export the design as JSON, as a ZIP theme package or as a PNG picture,
  back up all presets, import a theme or a backup. Imports go through the Storage Access Framework
  and every package is validated first: unsafe paths, executables and oversized files are refused.

## What is not built yet

- Freehand drawing with multiple layers and per-preset thumbnails.
- SVG / WEBP export.

The Home screen marks anything unfinished as "coming next" instead of pretending it works.

## Tech

Kotlin, Jetpack Compose, MVVM-ish single-activity state, WindowManager for the overlay,
DataStore for preferences and presets, Canvas rendering shared by the in-app preview and the
overlay so the preview matches what you get.

## Builds

Every push of source through the build pipeline produces a signed release APK:

`https://github.com/mandumandal007-prog/ringx/releases/download/v<version>/ringx-<versionnodots>.apk`

The CI job builds, publishes, downloads the public APK back, then checks the package name,
versionCode, versionName and signature before it reports success.

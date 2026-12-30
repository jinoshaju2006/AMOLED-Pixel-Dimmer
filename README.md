# EVO OLED DIMMER

Native Kotlin Android app that draws a customizable pure-black pixel mesh using a non-touchable `TYPE_ACCESSIBILITY_OVERLAY` owned by an Android AccessibilityService.

## Technical behaviour
- Mesh mode draws opaque #000000 geometric regions and leaves the rest of the overlay transparent.
- Coverage slider is 1–95%, with 10/20/30/40/50/60/75/90 presets.
- Square, checkerboard, fine pixel, diagonal and custom pattern choices.
- Cell size, black element size and horizontal/vertical spacing are independently adjustable.
- Combined mode adds an independently adjustable uniform dim layer on top of the mesh.
- Pixel shifting supports disabled, 30 sec, 1, 5 and 10 min intervals with horizontal, vertical or diagonal movement.
- Settings persist locally in SharedPreferences.
- Accessibility events are deliberately ignored; screen contents are not retrieved or logged.

## Permissions and Android limitations
Enable **EVO OLED DIMMER** under Android Settings → Accessibility → Installed/Downloaded apps. The service uses `TYPE_ACCESSIBILITY_OVERLAY`, so Android does not require the separate “Display over other apps” permission for this implementation. The window is marked non-focusable and non-touchable. Some OEMs or protected/system surfaces may restrict overlays.

Accessibility is used to own the cross-app overlay lifecycle; it does not control physical OLED pixels. The mesh is a software pattern. Geometric coverage is a target screen-area fraction; pixel rasterization and pattern-specific geometry can cause small edge/rounding differences. Pixel shifting is not a guarantee against burn-in. No battery-saving claim is made.

## Build
Open the project in Android Studio with JDK 17 and Android SDK 35 installed, then run:
```bash
gradle assembleDebug assembleRelease
```
Debug APK: `app/build/outputs/apk/debug/app-debug.apk`
Unsigned release APK: `app/build/outputs/apk/release/app-release-unsigned.apk`

GitHub Actions builds both APKs on pushes to main and uploads them as an artifact. The release APK is unsigned; sign it with your own release keystore before distribution.

## Install
Install the debug APK, launch EVO OLED DIMMER, enable the Accessibility service from the button, return to the app, and switch on FILTER POWER. The persistent notification includes a stop action.

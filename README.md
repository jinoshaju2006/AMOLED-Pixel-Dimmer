# AMOLED Pixel Dimmer

A lightweight Android overlay dimmer for OLED/AMOLED displays.

## Build APK
GitHub Actions builds a debug APK on every push to `main`. Open the repository's **Actions** tab, select the latest successful run, and download the `AMOLED-Pixel-Dimmer-APK` artifact.

## Install
Install the APK, open the app, grant **Display over other apps**, then tap **ACTIVATE DIMMER**. Use the floating slider to adjust the black overlay. Tap **TURN OFF** in the floating panel or open the app and use TURN OFF.

## Important
This app draws a translucent black overlay. On OLED/AMOLED displays, fully black regions emit no light, but Android apps cannot selectively power off physical pixels. The overlay can reduce visibility and may interfere with touch in areas occupied by its control panel. This is an unsigned debug APK; Android may show an install warning.

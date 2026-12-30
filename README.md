# Monochrome

Android app (8.0+) that turns the whole phone grayscale, from the app or a Quick Settings tile.

## Setup on the phone

- **Android 15 or newer:** open the app, tap *Open settings*, allow Monochrome. The app creates a
  system Mode whose only effect is grayscale; notifications are not silenced.
- **Android 8 to 14** (or if the above has no effect on your phone): turn on USB debugging and run once:

      adb shell pm grant com.minimal.mono android.permission.WRITE_SECURE_SETTINGS

  Android offers no on-phone way to grant this. The app then uses the system colour correction setting.

Turn monochrome off before uninstalling if you used the adb method, or the phone stays gray until you
turn off Color correction in Accessibility settings.

## Build

Open this folder in Android Studio and press Run. Needs JDK 17+ and Android SDK 35.
The APK lands in `app/build/outputs/apk/debug/app-debug.apk`.

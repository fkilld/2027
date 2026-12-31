# Year Left

A very small Android wallpaper that shows the current year and the days, hours and minutes left in it. Made for a Redmi Turbo 5 (Android 16, HyperOS 3). Java, no libraries.

## Install

1. On the phone, download [`dist/YearLeft.apk`](dist/YearLeft.apk) and open it. Allow your browser or file manager to install apps if asked.
2. If Android or HyperOS refuses it because the developer is not verified, install from a computer instead: `adb install YearLeft.apk`.
3. Open **Year Left**, tap **Set live wallpaper**, then set it. Choose **Home and lock screen** if offered.

## Lock screen

Xiaomi phones usually keep third-party live wallpapers off the lock screen. If yours does:

- **Lock screen picture**: the app draws the countdown as your lock screen wallpaper and redraws it when the screen turns on or off. Keep the live wallpaper on the home screen, since that keeps the app running. Turn off Glance or wallpaper carousel. This replaces your current lock screen picture.
- **Lock screen notification**: if the picture does not appear, use this. The phone counts the timer down by itself. Allow lock screen notifications for the app.

If the picture stops updating, open the app's info page and set battery to **No restrictions** and turn on **Autostart**.

## Battery

- Black background, so most of an AMOLED screen stays off.
- The live wallpaper draws once a minute, only while you can see it.
- No alarms, wake locks, network or background timers. The screen is never woken.

## Build

```sh
ANDROID_JAR=$ANDROID_HOME/platforms/android-36/android.jar ./build.sh
```

Needs a JDK, `aapt`, `zipalign`, `apksigner`, `openssl` and `d8` or `dalvik-exchange`. The first build creates a signing key in `keys/`. An APK signed with a different key will not install over an existing one, so uninstall first.

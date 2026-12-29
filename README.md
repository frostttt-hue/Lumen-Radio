# Lumen Radio

A Material Design 3 internet radio app for Android. It plays public streams from the Radio Browser directory and keeps favorites, history, and custom stations on the device.

## Features

- Home with popular, trending, local, and recently played stations
- Search with sort, codec, and bitrate filters
- Browse by genre, country, and language
- Favorites, listening history, and custom stream URLs
- Import and export favorites
- Mini player and a full now-playing screen
- Live song titles when a station sends ICY metadata
- Background playback with a media notification
- Sleep timer with a short fade-out
- Equalizer presets
- Volume control, share, and station details
- Light, dark, system, and Material You colors
- Data saver, HTTPS preference, and resume last station

## Build the APK

Needs JDK 17+ and an Android SDK with platform 35.

```bash
./gradlew :app:assembleRelease
```

The installable APK is `app/build/outputs/apk/release/app-release.apk`.

```bash
adb install -r app/build/outputs/apk/release/app-release.apk
```

Minimum Android version is 8.0 (API 26). Internet is required for the station directory and streams.

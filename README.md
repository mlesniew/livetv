# livetv

A personal live TV app for Android TV, for watching channels from a built-in tuner through the
Android TV Input Framework. It is developed for one set-top box (Android TV 10, `armeabi-v7a`)
and installed over ADB; it is not on Google Play.

## Origin

- [AOSP Live TV](https://android.googlesource.com/platform/packages/apps/TV) (Live Channels)
- → [tornado-bunk/tv_reorder_atv](https://github.com/tornado-bunk/tv_reorder_atv), which added the
  Gradle build, local channel reordering and channel banner settings
- → this repository

It installs as `io.github.mlesniew.livetv`, so it can sit next to the apps it comes from.

## Build

JDK 17 and Android SDK 34 are required.

```sh
gradle :assembleDebug
```

APKs are written to `build/outputs/apk/debug/`.

## License

Apache License 2.0, see [LICENSE](LICENSE). This is not an official Google or AOSP product.

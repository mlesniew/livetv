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

### Channel logos

To show logos for channels whose tuner provides none, put PNG files in
`local/logos/drawable-nodpi/` before building. A file is named `logo_<name>.png`, where `<name>` is
the channel name in lower case with only `a-z` and `0-9` left (`ł` becomes `l`, `+` becomes `plus`,
`&` becomes `and`). Logos are trademarks: do not commit them or publish an APK that contains them.

### Programmes from the internet

Some tuners load the guide so slowly that it always has gaps. *Settings > Guide source* switches the
guide, the channel banner and the IMDb ratings to programmes from [epg.ovh](https://epg.ovh), which
covers Polish channels. Channels are matched by name; the channel list never leaves the device. The app
checks the source once a day and keeps the last download for use without a connection. Programmes from
the two sources are never mixed, and those from the internet cannot be recorded.

### IMDb ratings

The guide shows IMDb ratings of films and series when the APK contains `local/imdb/imdb.tsv`, made
before building from the [IMDb non-commercial datasets](https://developer.imdb.com/non-commercial-datasets/).
Without the file the app builds and works as usual. Each line of the file is one title, with these
fields separated by tabs:

| Field | Value |
|---|---|
| kind | `f` for a film, `s` for a series |
| rating | for example `7.2`, or empty |
| votes | number of votes |
| year | first year, or empty |
| episodes | number of episodes, 0 if unknown |
| titles | Polish, primary and original title, separated by <code>&#124;</code> |
| people | cast and crew of a film, or words from character names of a series, separated by <code>&#124;</code> |

Titles and people are normalized: lower case, `ł` to `l`, `&` to `and`, no diacritics, and a single
space for everything outside `a-z` and `0-9`. Include titles with few votes or no rating too: they
show that a title is ambiguous.

IMDb data is for personal and non-commercial use only: do not commit the file or publish an APK that
contains it.

## License

Apache License 2.0, see [LICENSE](LICENSE). This is not an official Google or AOSP product.

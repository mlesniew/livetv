# Internet guide implementation plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan
> task-by-task.

**Goal:** the guide, the banner and the IMDb ratings can use programmes from epg.ovh instead of the tuner.

**Architecture:** `InternetEpg` downloads the XMLTV file, keeps the user's channels in memory and in one
file, and answers queries by channel. `ProgramDataManager` asks it instead of TvProvider when the setting
says so. Nothing is ever mixed.

**Tech stack:** Java 8, SAX, `HttpURLConnection`. No new libraries.

**Spec:** `docs/superpowers/specs/2027-01-01-internet-epg-design.md`

## Global constraints
- New code goes to `com.android.tv.data.internet`; AOSP files get only small edits.
- Java 8, AOSP style, 100 columns. Nothing from `local/` and no channel list in the repository.
- Source `https://epg.ovh/pl.gz`, one successful check a day, one hour between attempts.

## Review focus
- The download breaks halfway: the old programmes stay (Task 2: truncated input throws).
- The source has overlapping or repeated programmes: the guide gets a clean sequence (Task 1).
- A channel has a gap right now: its next programme still appears when it starts (Task 3, on the box).
- The box starts with a wrong clock: a last check "in the future" counts as due (Task 2).
- A channel is added later: the file is downloaded again even if unchanged (Task 2).

## Task 1: read XMLTV
Create `ChannelName`, `EpgEntry`, `GenreMapper`, `XmltvReader`; tests `ChannelNameTest`, `XmltvReaderTest`.
- `static String ChannelName.normalize(String)`: same rules as the design; "TVP 1 HD" and "TVP1" are equal.
- `EpgEntry(long startMillis, long endMillis, String title, String episodeTitle, String description,
  String genres)`; the last three may be null; `genres` is a TvContract genre string.
- `static String GenreMapper.toCanonical(String category)`, null when unknown.
- `static Map<String, List<EpgEntry>> XmltvReader.read(InputStream xml, Set<String> names, long
  endsAfterMillis) throws IOException`: keys are normalized names; of several matching source channels the
  one with the most programmes wins; sorted, without overlaps.
- [x] Tests: wanted channels only, best duplicate, time zone, advert dropped, "S2E5" to ", s. 2, odc. 5",
  title that already has "odc." unchanged, genres, overlap, truncated XML throws.
- [x] Implement, run `local/build.sh :testDebugUnitTest`, commit.

## Task 2: download and keep
Create `InternetEpgFile`, `InternetEpg`; test `InternetEpgFileTest`, `InternetEpgTest`.
- `InternetEpgFile(String etag, Set<String> names, Map<String, List<EpgEntry>> entries)`,
  `write(OutputStream)`, `static read(InputStream)`; both throw `IOException`.
- `InternetEpg`: `getInstance(Context)`, `isEnabled()`, `setEnabled(boolean)`,
  `start(ProgramDataManager)`, `Program getProgramAt(long channelId, long timeMillis)`,
  `Map<Long, ArrayList<Program>> getPrograms(long endsAfterMillis)`,
  `static boolean isDue(long nowMillis, long lastCheckMillis)`.
- The file is replaced with `AtomicFile`. A file without any programme counts as a failure.
- [x] Tests: round trip, truncated file throws, `isDue` after a day, before it, and with a future last check.
- [x] Implement, run the tests, commit.

## Task 3: use it
Modify `ProgramDataManager`, `ProgramRatings`, `TvApplication`, `SettingsFragment`, `strings.xml` (en, pl);
create `GuideSourceFragment`.
- All channels without a current programme keep the 5-10 minute retry in the Internet mode.
- Provider changes are ignored and `prefetchChannel` does nothing in the Internet mode: everything is loaded.
- [x] Implement, build, run the tests, update `README.md`, commit.
- [x] On the box: download time, memory, guide, banner, switching both ways, restart with a kept file.
- [ ] On the box: a failed download without network, and a programme change after a gap.

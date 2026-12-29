# IMDb Ratings Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show IMDb ratings of films and series in the guide, from a data file built into the APK.

**Architecture:** `local/imdb.py` turns the public IMDb files into one TSV asset. Pure Java classes parse EPG titles and match them in one pass over that file. `ProgramRatings` runs the match in the background and keeps the result in memory; the guide only looks titles up.

**Tech Stack:** Java 8, AGP 8.2.2, JUnit 4, Mockito 5; Python 3 for the local script.

**Spec:** `docs/superpowers/specs/2026-12-29-imdb-ratings-design.md`

## Global Constraints
- Never commit `local/`, IMDb data or EPG dumps. An APK with the data is not published.
- A wrong rating is worse than none. The number of votes never picks a title.
- Keep changes to AOSP files small; Java 8, 4 spaces, 100 columns; no new app libraries.
- The guide opens and scrolls as smoothly as before: no file or provider access on the main thread.
- Build: `local/build.sh`; tests: `local/build.sh :testDebugUnitTest`; install: `TV_HOST=<ip> local/install.sh`.
- One branch, `feat/imdb-ratings`; merge and push only when the owner says so.

## Review Focus
- The right title has few votes or no rating, and a foreign one has many: no rating, not the foreign one (Task 1 keeps such rows; Task 3 test).
- An episode title that is also a series name (`Zig i Sharko - Na dobre i na złe, odc. 1`): never used as the name (Task 2 test).
- Two different films with the same title in one week: no rating (Task 3 test).
- Ratings arrive while the guide is open: tiles update and focus stays where it was (Task 5, box check).
- Build without `local/imdb/`, or a damaged line in the file: the app works, without ratings (Tasks 3 and 4).

## Data file: `local/imdb/imdb.tsv` (UTF-8, one title per line)
`kind` (`f` or `s`) · `rating` (`7.2`, or empty) · `votes` · `year` · `episodes` (0 = unknown) · `titles` (normalized, `|`) · `people` (normalized, `|`)

`people` are full names of cast and crew for films, and single words longer than 3 letters from character names for series.

**Normalization**, the same in Python and Java, in this order: lower case, `ł` to `l`, `&` to ` and `, NFD, drop combining marks, every run outside `[a-z0-9]` to one space, trim.

### Task 1: Data script (local only, nothing to commit)
**Files:** Create `local/imdb.py`; it writes `local/imdb/imdb.tsv`. Copy the EPG dump to `local/epg.tsv`.

- [ ] **Step 1:** Write the script. Input: a folder with `title.{ratings,basics,akas,principals,episode}.tsv.gz` and `name.basics.tsv.gz`, downloaded in parallel when missing. Films are `movie`, `tvMovie`, `video`; series are `tvSeries`, `tvMiniSeries`. Keep a title that has a `PL` title, with any number of votes or none, or at least 1000 votes. `titles` holds the Polish, primary and original ones.
- [ ] **Step 2:** Run it. Expect about 116,000 lines. Print the size, raw and gzipped. If the gzipped size is over 15 MB, keep only the first 10 people of a film.
- [ ] **Step 3:** Look up by hand: `Kamerdyner`, `Joker`, `Na sygnale` (both series, the Polish one with its characters), `Farma Clarksona`.

### Task 2: Read EPG titles
**Files:** Create `src/com/android/tv/data/imdb/TitleText.java`, `EpgTitle.java` (same folder); tests in `tests/gradle/src/com/android/tv/data/imdb/`.

**Interfaces, produced** (no Android imports, so they also run on a computer):
- `static String TitleText.normalize(String text)`
- `@Nullable static EpgTitle EpgTitle.parse(@Nullable String title, @Nullable String[] genres, long durationMillis)`: null when the programme gets no rating.
- Fields: `boolean isSeries`, `List<String> names` (normalized, in the order to try), `int episode` (0 = none), `boolean strict` (a series outside `MOVIES` and `FAMILY_KIDS`).

Rules:
- Series marker, case-insensitive: `odc. N`, `s. N`, `s.N`, `seria N`, `sezon N`, where N is a number or a Roman numeral. The name is the text before the first marker, without trailing ` -,.:(`.
- Strands, dropped from the start when followed by ` - `, for both kinds: Wieczorynka, Dla niesłyszących, Angielskie śniadanie, Serialowa nostalgia, Od ucha do ucha, Kino nocne, Kino mocnych wrażeń, Hit na sobotę, Gwiazdy w południe, Bilet do kina, Klasyka kina, Retro kino, Panorama kina polskiego, Na wschód od Hollywood, Zakochana Jedynka.
- Series names: the whole name, then with ` - ` parts removed from the end one by one. Film names: only the whole title.
- `NEWS` gives null. A film needs `MOVIES` and at least 70 minutes.

- [ ] **Step 1:** Write the failing tests:
```java
assertEquals("zolc and spolka 2", normalize(" Żółć & Spółka: 2"));
// series: title -> names, episode
"Vera - s. IX, odc. 1"                         -> [vera], 1
"Zig i Sharko - Na dobre i na złe, odc. 1"     -> [zig i sharko na dobre i na zle, zig i sharko], 1
"Sprawiedliwi - Wydział Kryminalny - s. XXI, odc. 1052" -> [sprawiedliwi wydzial kryminalny, sprawiedliwi], 1052
"Serialowa nostalgia - Dom - odc. 1/25 - Co"   -> [dom], 1
"Blondynka s.IX - Odc. 101 (seria 9, odc. 2)"  -> [blondynka], 101
"Hardcorowy lombard - s. I"                    -> [hardcorowy lombard], 0
// films, 120 min, MOVIES
"Kino nocne - Angol"                           -> [angol], not a series
"Rocky 5"                                      -> [rocky 5], not a series
// null
"24 godziny - odc. 142" with NEWS; "Joker" with 69 min; "Joker" with EDUCATION; null; " "
// strict: true for EDUCATION, GAMING and no genre; false for MOVIES and FAMILY_KIDS
```
- [ ] **Step 2:** Run them; they fail because the classes are missing. Implement. Run again: pass.
- [ ] **Step 3:** Commit: `feat: read film and series names from EPG titles`.

### Task 3: Match titles
**Files:** Create `ImdbRating.java`, `ImdbMatcher.java` in the same folder, with `ImdbMatcherTest.java`.

**Interfaces, produced:**
- `ImdbRating`: `final String score` (`7,2`, always a comma), `final String year` (may be empty).
- `ImdbMatcher.add(@Nullable String title, @Nullable String[] genres, long durationMillis, @Nullable String description)`: called for every programme.
- `Map<String, ImdbRating> ImdbMatcher.match(BufferedReader data) throws IOException`: one pass over the file; the key is `key(title, isSeries)`.
- `static String ImdbMatcher.key(String title, boolean isSeries)`.

Programmes are grouped by kind and names, and their descriptions are joined. Rules:
- The first name in `names` with any candidate of the same kind is used.
- **Film.** Names from the description are the comma-separated parts inside `(...)` that contain a space, normalized. Only those that occur in some film of the file count. One candidate wins, unless such names exist and none is in its `people`. Of several, the only one with a name in its `people` wins.
- **Series.** A hit is a character word whose first `max(4, length - 1)` letters start a word of the joined descriptions. This allows Polish case endings. One candidate wins. Of several, the one with at least 2 hits and at least twice as many as the next wins. If none has 2 hits, candidates with `episodes > 0` and highest episode in the EPG `> 3 * episodes` are dropped, and a single one left wins.
- When `strict`, a winner with `episodes > 0` and highest episode `> 3 * episodes` is refused.
- Last of all, a winner with fewer than 50 votes or no rating is refused.
- A line with too few fields or a bad number is skipped.

- [ ] **Step 1:** Write the failing tests, each with its own few data lines:
  - `film_oneCandidate`: `Kamerdyner`, 7.2, 2013 gives score `7,2` and year `2013`.
  - `film_actorPicksLessPopular`: `Joker` 2019 (many votes) and `Wild Card` 2015 titled `joker` with `jason statham`; description `(Jason Statham)` gives 2015.
  - `film_severalWithoutActors_none`; `film_twoSameTitlesInEpg_none` (each description names an actor of another candidate).
  - `film_onlyCandidateWithoutTheActor_none` (the actor occurs in another film of the file); `film_unknownPersonIsIgnored` (rating stays).
  - `series_charactersBeatEpisodeCount`: `na sygnale`, Casualty with 1422 episodes, the Polish one with 542 and characters `banach`, `artur`; episode 972 gives the Polish one.
  - `series_episodeCountDecides`: 2 and 108 episodes, episode 101, no hits, gives the second.
  - `series_equalCharacters_none`; `series_strictTooManyEpisodes_none` (586 of 8); `series_sameButNotStrict` (rating stays).
  - `fewVotesWinnerDoesNotPassToOther`: `detektywi`, characters pick the one with 17 votes, gives nothing.
  - `votes49_none`, `votes50_rating`; `filmAndSeriesDoNotMix`; `damagedLineIsSkipped`; `emptyFile_none`.
- [ ] **Step 2:** Run them; they fail. Implement. Run again: pass.
- [ ] **Step 3:** Compile the classes with a small local main and run it on `local/epg.tsv` and `local/imdb/imdb.tsv`. Expect about 75% of film titles before the vote limit, 59% of `MOVIES` and `FAMILY_KIDS` series airings, and `Farma Clarksona` 9,0. No rating for `24 godziny`, `Interwencja` and `MacGyver`. Read the whole list of matches for wrong ones. Note the running time.
- [ ] **Step 4:** Commit: `feat: match EPG titles with IMDb`.

### Task 4: Load ratings in the app
**Files:** Create `src/com/android/tv/data/ProgramRatings.java`. Modify `build.gradle`, `src/com/android/tv/TvApplication.java` (`getProgramDataManager`), `README.md`.

**Interfaces, produced** (main thread):
- `static ProgramRatings getInstance(Context context)`
- `@Nullable ImdbRating get(@Nullable Program program)`
- `void addListener(Runnable)`, `void removeListener(Runnable)`: called on the main thread after a new result.
- `void refresh()`: asks for a new match; does nothing when the APK has no `imdb.tsv`.

- [ ] **Step 1:** In `build.gradle` add `local/imdb` to `assets.srcDirs` when it exists, next to the logos. README: how to make the file, that it is for personal and non-commercial use, and that an APK with it must not be published.
- [ ] **Step 2:** Implement. One background thread with low priority reads title, genre, times and both descriptions of all programmes from the provider itself, because the guide's own query has no descriptions. It matches only when the set of titles changed, and at most once in 10 minutes. A request that comes earlier waits until then. On an error it logs and keeps the old result.
- [ ] **Step 3:** After the `ProgramDataManager` is created, add a callback whose `onProgramUpdated` calls `refresh()`.
- [ ] **Step 4:** Run all tests, and `:assembleDebug` with and without `local/imdb/`: both pass. Compare the APK size. For the check without it, rename the folder and put it back.
- [ ] **Step 5:** Commit: `feat: load IMDb ratings in the background`.

### Task 5: Show ratings in the guide
**Files:** Modify `ProgramItemView.java` (`setValues`), `ProgramTableAdapter.java` (`updateDetailView`, attach and detach), `res/layout/program_guide_table_row_detail.xml`. Create `src/com/android/tv/guide/RatingText.java` with a test.

**Interfaces, produced:**
- `static String RatingText.tileTitle(String title, @Nullable ImdbRating rating)`: `★ 7,2 Kamerdyner`, or the title alone.
- `@Nullable static String RatingText.detail(@Nullable ImdbRating rating)`: `IMDb 7,2 (2013)`, or `IMDb 7,2` without a year.

- [ ] **Step 1:** Write the failing tests for these strings, including null; run them; implement; run again: pass.
- [ ] **Step 2:** Tile: use `tileTitle` for `updateText` only, when the entry is not a gap and not blocked. The spoken description stays as it is.
- [ ] **Step 3:** Details: add a text view `imdb_rating` in the row with the time, after `critic_scores`, styled like `time`. Fill it with `updateTextView`; hide it for a blocked programme and for one without information. `CriticScore` is not used, because it needs a logo URL.
- [ ] **Step 4:** While the adapter is attached, listen to `ProgramRatings`. On a new result, call `notifyItemRangeChanged` with a payload on the row adapters and on the table, as `onTableEntryChanged` does, so that focus stays.
- [ ] **Step 5:** Run all tests, build, commit: `feat: show IMDb ratings in the guide`.

### Task 6: Check on the box
- [ ] **Step 1:** Install. Log the match time on the box and the memory before and after. If a match takes over 30 seconds, stop and tell the owner.
- [ ] **Step 2:** Open the guide right after a cold start: ratings appear later, focus stays, scrolling is smooth.
- [ ] **Step 3:** Screenshots: a film and a series with a rating, one without, a narrow tile, the details with the year. No rating stays on a wrong tile after scrolling.
- [ ] **Step 4:** Compare five ratings with IMDb.
- [ ] **Step 5:** Review the whole diff, run all tests again, update `local/HANDOFF.md`, and ask the owner to look at it on the TV before the merge.

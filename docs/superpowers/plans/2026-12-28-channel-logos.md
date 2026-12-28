# Channel Logos Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Show channel logos built into the APK in the banner and the guide, while the logo files stay out of the repository.

**Architecture:** A new class, `BundledChannelLogos`, turns a channel name into a drawable resource name and URI. `ChannelImpl` and `ChannelDataManager` ask it first and fall back to the tuner's logo. Gradle adds `local/logos/` as a resource folder when it exists; a local script fills it.

**Tech Stack:** Java 8, AGP 8.2.2, JUnit 4, Mockito 5; Python 3 for the local script.

**Spec:** `docs/superpowers/specs/2026-12-28-channel-logos-design.md`

## Global Constraints
- Never commit `local/`, logo files, the channel list or the exceptions that reveal it.
- Keep changes to AOSP files small; Java 8, 4 spaces, 100 columns; no new app libraries.
- Build: `local/build.sh`; tests: `local/build.sh :testDebugUnitTest`; install: `TV_HOST=<ip> local/install.sh`.
- One PR to `mlesniew/livetv`; only the owner merges.

## Review Focus
- Missing, blank or non-Latin channel name: no crash, the name is shown as today (Task 1 test).
- Polish letters, spaces, `+`: give a valid resource name, and `X+` differs from `X` (Task 1 test).
- Channel data updated by a rescan: the logo flag survives `copyFrom` (Task 1, step 4; box check in Task 3).
- First banner after a cold start: the logo is there, not only after the next channel change (Task 3).
- Clean clone without `local/logos/`: builds and shows names (Task 1, step 5).

### Task 1: Use bundled logos (branch `channel-logos`)
**Files:** Create `src/com/android/tv/data/BundledChannelLogos.java`, `tests/gradle/src/com/android/tv/data/BundledChannelLogosTest.java`. Modify `build.gradle` (main `sourceSets`), `ChannelImpl.java` (`prefetchImage`, `loadBitmap`, `getImageUriString`), `ChannelDataManager.java` (`QueryAllChannelsTask.onPostExecute`), `README.md`.

**Interfaces, produced:**
- `@Nullable static String toResourceName(@Nullable String displayName)`: `logo_` + key, or null when the key is empty.
- `@Nullable static String findUri(Context context, @Nullable String displayName)`: `android.resource://<package>/drawable/<name>`, or null when the APK has no such drawable.

Key rule, in this order: lower case (`Locale.ROOT`), `ł` to `l`, NFD, `+` to `plus`, `&` to `and`, drop everything outside `[a-z0-9]`.

- [ ] **Step 1:** Write the failing tests:
```java
assertEquals("logo_tvp1", toResourceName("TVP1"));
assertEquals("logo_kanal2hd", toResourceName(" Kanał  2 HD"));
assertEquals("logo_zolc", toResourceName("Żółć"));
assertEquals("logo_xplus", toResourceName("X+"));
assertNull(toResourceName(null));
assertNull(toResourceName(" "));
assertNull(toResourceName("Россия"));
// findUri, with mocked Context and Resources (getIdentifier returns 7, then 0)
assertEquals("android.resource://pkg/drawable/logo_tvp1", findUri(context, "TVP1"));
assertNull(findUri(context, "TVP1"));
```
- [ ] **Step 2:** Run the tests; they fail because the class is missing.
- [ ] **Step 3:** Implement the class with `Resources.getIdentifier(name, "drawable", context.getPackageName())`; build the URI as a plain string, so the unit test needs no Android `Uri`.
- [ ] **Step 4:** Connect it. `getImageUriString(Context, int)` returns `findUri(...)` for a channel logo when it is not null. In the `onPostExecute` channel loop, before the new/updated split, call `channel.setChannelLogoExist(true)` when `findUri` is not null; start `CheckChannelLogoExistTask` only for new channels without a bundled logo.
- [ ] **Step 5:** In `build.gradle` add `local/logos` to `res.srcDirs` when `file('local/logos').exists()`. Run tests and `:assembleDebug` without the folder: both pass.
- [ ] **Step 6:** Add two README lines: optional logos go to `local/logos/drawable-nodpi/logo_<key>.png`; they are trademarks, so do not commit them or publish an APK with them.
- [ ] **Step 7:** Commit: `feat: show channel logos built into the app`.

### Task 2: Collect the logos (local only, nothing to commit)
**Files:** Create `local/logos.py`; it writes `local/logos/drawable-nodpi/logo_<key>.png`.

- [ ] **Step 1:** Write the script. Input: `local/tuner-data.txt` and the picons release pack `utf8snp-full.220x132-190x102.light.on.transparent`. Same key rule as Task 1, applied to channel names and to pack file names; an exceptions table in the script wins over the match. It prints channels without a logo.
- [ ] **Step 2:** Run it. Expect about 45 of 56 matched; the rest are mostly test channels.
- [ ] **Step 3:** Put all logos with their channel names on one sheet with the guide's background (`#37474F`). Look at each: right station, readable. Fix through the exceptions table.
- [ ] **Step 4:** Build; `aapt2 dump resources` lists the `logo_*` drawables. `git status` shows no logo files.

### Task 3: Check on the box and open the PR
- [ ] **Step 1:** Install. Cold start: the first banner has the logo, number and name.
- [ ] **Step 2:** Change channels, including one without a logo: no logo of the previous channel stays.
- [ ] **Step 3:** Open the guide and scroll: logos replace names; channels without a logo show the name; no logo lands on the wrong row.
- [ ] **Step 4:** Check that logos stay after leaving and reopening the app.
- [ ] **Step 5:** Self-review the diff, run all tests again, push, open the PR. Update `local/HANDOFF.md`.

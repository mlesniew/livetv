# Repository Guidelines

Personal Android TV app, forked from `tornado-bunk/tv_reorder_atv` (AOSP Live TV). See `README.md`.

## Layout
- `src/`: the app; `common/`: shared library module; `tuner/`: AOSP tuner, not part of the app build.
- `res/`, `material_res/`: resources. The manifest is `AndroidManifest_common.xml`.
- `tests/gradle/`: unit tests run by Gradle. The rest of `tests/` is from AOSP and is not wired in.
- `docs/superpowers/`: designs and plans.

## Rules
- The Java namespace stays `com.android.tv`, so changes can still be merged from upstream. Only the
  application id is `io.github.mlesniew.livetv`; `CommonConstants.BASE_PACKAGE` must match it.
- Keep changes to AOSP files small; put new logic in new classes.
- Java 8, AOSP style, 4 spaces, 100 columns.
- The repository is public. Never commit IP addresses, serial numbers, channel lists, channel logos
  or anything from `local/`.

## Build and check
- `gradle :assembleDebug` (JDK 17, SDK 34).
- `gradle :testDebugUnitTest` runs the unit tests.
- Check every change on a real box. The tuner picture may be missing from screenshots.
- `uiautomator` turns accessibility on, which changes the interface: do not use it to time overlays.

## Branches and merging
- One topic per branch.
- Pull requests are not needed. When the owner has approved the change, merge the branch locally into
  `main` with a merge commit (`git merge --no-ff`) and push `main` to `mlesniew/livetv`.
- Merge and push only when the owner says so. Never push or open PRs in the upstream repository.

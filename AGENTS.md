# AGENTS.md

Kanji Dojo — personal fork of an F-Droid kanji/vocab learning app. Kotlin Multiplatform + Compose Multiplatform. Android (single `fdroid` flavor) is primary; desktop (jvm) secondary. Solo maintainer; git history/blame is not a concern. Sync is Google Drive-only (each user connects their own Drive); no author server, no accounts, no subscriptions.

## Commands

### Compile gate (run when a feature's code changes are complete, all three targets)
```
./gradlew :app:compileFdroidDebugKotlin :core:compileKotlinJvm :desktopApp:compileKotlinJvm
```

### Full gate (compile + detekt on every module source set)
```
./gradlew verifyAll
```
- Auto-fix: `./gradlew <one-detekt-task> --auto-correct`. Gradle applies the flag only to the task immediately preceding it — one task per invocation, never batched.

### Android APK + emulator loop
```
./gradlew :app:assembleFdroidDebug
adb install -r app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk
adb shell am start -n io.github.arseniishub.kanjidojo.dev/io.github.arseniishub.kanjidojo.presentation.screen.main.FdroidMainActivity
```
- adb lives in `/opt/android-sdk/platform-tools/`. AVD `test`, GUI on `:0`, screen 1080×2340.
- Screenshot: `adb shell screencap -p /sdcard/x.png && adb pull /sdcard/x.png <dest>`.
- Crash check: `adb logcat -d -s AndroidRuntime:E | grep -c FATAL` — must be 0. App log tag: `KanjiDojo`.
- Known tap coordinates (drift when content changes): Settings tab ≈ (948, 2180); Sync row ≈ (153, 1297).

### Git
- Commits: authorized, do them. Pushes: ONLY on explicit user instruction.
- No GitHub issues — never reference or create issue links.
- Branch `develop`; origin `github.com/ArseniiShub/Kanji-Dojo` (public).

## Structure

```
core/                                    the shared module (93% of code)
  src/commonMain/kotlin/io/github/arseniishub/kanjidojo/
    core/                                domain: appData (dictionary repo), userData, srs, sync/drive, logger
    presentation/                        UI: screen/main/screen/<feature>/ + common/ (shared composables, resources)
    di/                                  Koin modules (AppModule aggregates per-screen modules)
  src/androidMain/                       Android actuals (DB provider, platform bits)
  src/jvmMain/                           JVM actuals
  src/commonMain/sqldelight_app_data/    dictionary .sq schema (NO migrations — see Databases)
  src/commonMain/sqldelight_user_data/   UserData.sq + migrations/
  src/commonMain/composeResources/       values/ + values-ja/ strings, drawable/, files/
app/                                     Android entry: src/main/kotlin/ (application, DI, previews, Android UI helpers) + src/fdroid/kotlin/ (FdroidMainActivity)
desktopApp/                              Compose desktop entry (src/jvmMain/) + linux/ packaging (flatpak, snap, AppImage)
buildSrc/                                AppVersion.kt, AppAssets.kt (asset names + data version)
data/dict/ scripts/                      dictionary data (text in git, asset built from it)
```

### Feature folder pattern (general shape — vary by complexity, don't add boilerplate)
```
presentation/screen/main/screen/<name>/
  <Name>Screen.kt          navigation + wiring (may contain the UI itself for simple screens)
  <Name>ScreenUI.kt        composables (omit for trivial screens)
  <Name>ScreenContract.kt  state + ViewModel interface
  <Name>ViewModel.kt       only for stateful screens (about/backup/credits have none)
  useCase/                complex screens only (deckEdit, info, practice_*); credits keeps use cases flat
  <name>ScreenModule       Koin module when DI is needed — register in di/AppModule.kt
```
- `home/` nests its sub-screens (generalDashboard, settings, stats, search, …) under its own `screen/` subdirectory.
- `practiceCommon/` is shared practice UI components, not a screen — no module, no contract.

## Hard rules

### Strings
- `composeResources/values/strings.xml` and `values-ja/strings.xml` are edited TOGETHER. Every string exists in both.
- `presentation/common/resources/string/` (`EnglishStrings`/`JapaneseStrings` implementing `Strings`) builds AnnotatedStrings programmatically (dates, links) — separate role from composeResources; do not conflate.

### Databases — two, different mechanisms
1. **Dictionary DB `kanji_data`**: the dictionary is text SQL in `data/dict/` (git-tracked — schema + one INSERT file per table); the `generateDictAsset` Gradle task regenerates the asset `kanji-dojo-data-base.sql` + `.sha256` sidecar from it (git-ignored build artifact). The app re-extracts when the bundled hash differs from the hash recorded beside the local DB. `AppAssets.APP_DATA_DATABASE_VERSION` is the SQLDelight schema version — bump only on schema changes, never for data edits. Never hand-edit the asset; edit `data/dict/` and rebuild.
2. **User DB**: SQLDelight migrations in `core/src/commonMain/sqldelight_user_data/migrations/`. File `N.sqm` migrates N → N+1 and MUST end with `PRAGMA user_version = N+1`. Generated `*.sql` assets are git-ignored.

### Versions
- App version (`buildSrc/AppVersion.kt`): bump ONLY on feature completion or explicit request.
- Data version (`AppAssets.APP_DATA_DATABASE_VERSION`): SQLDelight schema version — bump only on schema changes; data edits need no bump (hash-based freshness).

### Build
- Single `fdroid` flavor. Debug: `applicationIdSuffix = ".dev"`, `versionNameSuffix = "-debug"`.
- Display name stays "Kanji Dojo". Package/namespace: `io.github.arseniishub.kanjidojo`.

### Behavior
- No useless comments. Comments explain WHY, never restate WHAT.
- Fail fast; verification gates fail closed — never report success on a failing check.
- Never relaunch the desktop app on `:0`. Never handle sudo passwords.
- Repo-wide bulk edits: some paths contain spaces (`Kanji Dojo.desktop`) — use `git ls-files -z | xargs -0`.

### Dictionary content curation
- Curation = editing rows in `data/dict/` (text SQL), then `scripts/build_asset.py` + `asset_check.py verify` (see `scripts/README.md`).
- Sense attribution: user's judgment is authority; JMdict is only a hint.
- Descriptions: factual, nuance-only, no apostrophes, no cross-references, single-line.
- Custom sentences may contain inflected forms.

## Known gotchas

### Kotlin
- `flatMapLatest { when ... }` with mixed `Flow<Subtype>` branches fails type inference — pin it: `val x: Flow<ScreenState> = when (...)`.

### Compose
- No `pathData` string overload; `arcToRelative` uses the old theta signature; a nullable function param must be typed `(PathBuilder.() -> Unit)?`.
- `ExtraIcons` extension properties need individual per-property imports.
- `ContentAlpha` / `Shapes.full` don't exist — check whether you're on M2 or M3 API before writing.
- M2 `ModalBottomSheetLayout` gets clipped by `clipToBounds()` ancestors.

### Drive API v3
- Default metadata projection is a 4-field stub — always pass explicit `fields=`.
- Files have no `etag`. Resumable upload PUT 200 returns a stub body. `alt=media` download works. DELETE → 204.
- Ghost folder ids: delete-before-recreate (404 → clear folder id → recreate → retry once).

### Sync design facts
- Scope `drive.file`, visible "Kanji Dojo" folder. Backups: `kanji_dojo_backup_<UTC timestamp>Z.zip`, max 5, prune oldest.
- OAuth: PKCE + browser; redirect scheme = reversed client ID — package-independent, namespace changes never affect OAuth.
- No etag concurrency. No merge logic — existing pick-a-side conflict dialog only.

## Standard verification (emulator smoke)
1. `./gradlew :app:assembleFdroidDebug`
2. `adb install -r` the debug APK
3. Launch, wait, screencap, pull, inspect the screenshot
4. FATAL count from logcat = 0
5. Existing user data survives (DB opens without upgrade)

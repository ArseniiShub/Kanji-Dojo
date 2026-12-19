# scripts

Maintenance tools for the dictionary data. The dictionary itself is text:
`data/dict/` (git-tracked) — `schema.sql` plus one INSERT file per table.
The SQLite asset under `core/src/commonMain/composeResources/files/` is a
build artifact regenerated from it (git-ignored; on a fresh clone run
`build_asset.py` once before building).

| script | what it does |
| --- | --- |
| `build_asset.py` | builds the asset from `data/dict/`: schema + every table file, then integrity + FK checks — fails closed, writes nothing on violation. |
| `dump_asset.py` | re-dump: asset → text SQL in `data/dict/`. Only for data that originates in the binary; afterwards the text files are the source of truth. |
| `asset_check.py` | `stats` / `verify` / `gap-report` — inspect an asset, check integrity + deck-word sentence coverage, list deck words with zero sentences |
| `manage_dict.py` | `backfill-word-ids` (resolve manual deck entries to dictionary entries) / `remap-word-ids` (re-resolve stale deck word_ids); both dry-run by default |

## Workflow (dictionary data change)

1. Edit rows in `data/dict/` — plain SQL INSERTs; grep the table's file for
   the word or id. New content means a new data version.
2. `python3 scripts/build_asset.py core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN+1.sql`
   — fails closed on any integrity/FK violation.
3. `python3 scripts/asset_check.py verify ASSET` — must pass.
4. Bump `AppDataDatabaseVersion` in `buildSrc/src/main/kotlin/AppAssets.kt`
   (the asset file name follows it).
5. Purge stale `*vN-1.sql` copies from `core/build` and `app/build`
   intermediates before building — Compose resource caching keeps deleted
   files alive otherwise.
6. `./gradlew assembleFdroidRelease`; verify the APK's asset hash against
   the built file; copy the APK to `publish/`; commit.

`PrepareAssetsTask` prunes any file not listed in `AppAssets`
`expectedAssets`.

## Build notes

- lintVital runs as the release gate; skip it with `-x lintVitalFdroidRelease` if ever needed.

- `-PkanjiDojoAndroidOnly` — drops the `:desktopApp` module and core's jvm
  target from the build entirely; use when iterating Android-only.

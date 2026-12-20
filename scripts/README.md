# scripts

Maintenance tools for the dictionary data. The dictionary itself is text:
`data/dict/` (git-tracked) — `schema.sql` plus one INSERT file per table.
The SQLite asset under `core/src/commonMain/composeResources/files/`
(`kanji-dojo-data-base.sql` + `.sha256` sidecar) is a build artifact — the
`generateDictAsset` Gradle task regenerates it from `data/dict/` on every build.

| script | what it does |
| --- | --- |
| `build_asset.py` | builds the asset from `data/dict/`: schema + every table file, then integrity + FK checks — fails closed, writes nothing on violation; writes the `.sha256` sidecar. |
| `asset_check.py` | `stats` / `verify` / `gap-report` — inspect an asset, check integrity + deck-word sentence coverage, list deck words with zero sentences |
| `manage_dict.py` | `backfill-word-ids` (resolve manual deck entries to dictionary entries) / `remap-word-ids` (re-resolve stale deck word_ids); both dry-run by default |

## Workflow (dictionary data change)

1. Edit rows in `data/dict/` — plain SQL INSERTs; grep the table's file for
   the word or id.
2. Build — `generateDictAsset` regenerates the asset + sidecar automatically.
   By hand: `python3 scripts/build_asset.py
   core/src/commonMain/composeResources/files/kanji-dojo-data-base.sql`
   (fails closed on any integrity/FK violation).
3. `python3 scripts/asset_check.py verify
   core/src/commonMain/composeResources/files/kanji-dojo-data-base.sql`
   — must pass.
4. `./gradlew assembleFdroidRelease`; copy the APK to `publish/`; commit.

No version bump, no intermediate purge: the asset filename is fixed and the
app re-extracts on hash mismatch.

`PrepareAssetsTask` prunes any file not listed in `AppAssets`
`expectedAssets`.

## Build notes

- lintVital runs as the release gate; skip it with `-x lintVitalFdroidRelease` if ever needed.

- `-PkanjiDojoAndroidOnly` — drops the `:desktopApp` module and core's jvm
  target from the build entirely; use when iterating Android-only.

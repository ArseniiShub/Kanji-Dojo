# scripts

Maintenance tools for the fork's data assets. Fork-local, `develop` branch;
the public Kanji-Dojo-Data repo is read-only and nothing is pushed without
explicit review.

| script | what it does |
| --- | --- |
| `asset_check.py` | `stats` / `verify` / `gap-report` — inspect an asset, check integrity + deck-word sentence coverage, list deck words with zero sentences |
| `manage_dict.py` | `add-words` (hand-crafted dictionary entries, reserved id range 9000000–9999999, self-checks the app's reading-pair resolution reaches them) / `backfill-word-ids` (resolve manual deck entries the way the app's info screen does; dry-run by default) |
| `bake_similarity_notes.py` | bakes `curation/sense_descriptions.tsv` + `curation/similarity_groups.tsv` into the asset's `vocab_sense_note` / `vocab_similarity_member` tables. Fail-closed; meaning rows are edges closed into connected components (flat, all-pairwise pages); member rows and group headers carry curated examples. Rules: `curation/SIMILAR_WORDS_RULES.md`. |

The build inputs live in `data/` (git-ignored except its README — see
`data/README.md`). The shipped asset's single source of truth is
`core/src/commonMain/composeResources/files/` (`*.sql` is git-ignored), and
`PrepareAssetsTask` prunes any file that does not match `AppDataDatabaseVersion`.

## Ship workflow (new data version)

1. Bake/transform the new asset to
   `core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN+1.sql`.
2. `asset_check.py verify ASSET` — must pass.
3. Bump `AppDataDatabaseVersion` in `buildSrc/src/main/kotlin/AppAssets.kt`
   (the asset file name follows it).
4. Purge stale `*vN-1.sql` copies from `core/build` and `app/build`
   intermediates before building — Compose resource caching keeps deleted
   files alive otherwise.
5. `./gradlew assembleFdroidRelease`; verify the APK's asset hash against
   the baked file; copy the APK to `publish/`; commit.
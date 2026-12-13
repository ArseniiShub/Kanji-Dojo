# scripts

Maintenance tools for the fork's data assets. Everything here is fork-local
and lives on the `develop` branch; nothing is pushed anywhere without
explicit review. The public Kanji-Dojo-Data repo is read-only.

The sentence-pipeline scripts that fed the example-sentence work
(`add_sentences.py`, `gen_sentence_words.py`, `expand_dict_manual_words.py`,
the v24/v25 builders) were removed as obsolete tooling. Sentences live in the
asset as the Tatoeba corpus (`sentence` + `sentence_word` lemma index) linked
through curated `vocab_sense_example` rows, surfaced by the app's
LEMMA → CURATED → SURFACE policy (`VocabExampleSentences.kt`).

## Tools

| script | what it does |
| --- | --- |
| `asset_check.py` | `stats` / `verify` / `gap-report` — inspect an asset, check integrity + deck-word sentence coverage, list deck words with zero sentences |
| `manage_dict.py` | `add-words` (hand-crafted dictionary entries, reserved id range 9000000–9999999, self-checks the app's reading-pair resolution reaches them) / `backfill-word-ids` (resolve manual deck entries the way the app's info screen does; dry-run by default) |
| `bake_similarity_notes.py` | bakes `curation/sense_descriptions.tsv` + `curation/similarity_groups.tsv` into an asset's `vocab_sense_note` / `vocab_similarity_member` tables (fail-closed: senses must belong to their entries, every referenced (entry, sense) needs a description, examples non-empty; pair rows are edges and groups are their connected components, so every member's page lists every other member — flat, all-pairwise; every member row carries examples, falling back to the member's own from its first curated row). The Homophones section is not baked — the app derives it mechanically from the dictionary. |

The build inputs live in `data/` (git-ignored except its README — see
`data/README.md`). The shipped asset's single source of truth is
`core/src/commonMain/composeResources/files/` (`*.sql` is git-ignored), and
`PrepareAssetsTask` prunes any file that does not match `AppDataDatabaseVersion`.

## Ship workflow (new data version)

1. Build the new asset with a transform script, writing it to
   `core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN+1.sql`.
2. `asset_check.py verify ASSET` — must pass.
3. Bump `AppDataDatabaseVersion` in `buildSrc/src/main/kotlin/AppAssets.kt`
   (the asset file name follows it).
4. Purge stale `*vN-1.sql` copies from `core/build` and `app/build`
   intermediates before building (Compose resource caching keeps deleted
   files alive otherwise — this has bitten every version bump so far).
5. `./gradlew assembleFdroidRelease`, verify `BUILD SUCCESSFUL` in the log
   and the APK's asset list, `adb install -r`, check `kanji_data` on device
   (user_version, integrity), copy the APK to `publish/`, commit.

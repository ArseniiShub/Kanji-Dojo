# scripts

Maintenance tools for the fork's data assets. Fork-local, `develop` branch;
the public Kanji-Dojo-Data repo is read-only and nothing is pushed without
explicit review.

| script | what it does |
| --- | --- |
| `asset_check.py` | `stats` / `verify` / `gap-report` — inspect an asset, check integrity + deck-word sentence coverage, list deck words with zero sentences |
| `manage_dict.py` | `add-words` (hand-crafted dictionary entries, reserved id range 9000000–9999999, self-checks the app's reading-pair resolution reaches them) / `backfill-word-ids` (resolve manual deck entries the way the app's info screen does; dry-run by default) |
| `bake_similarity_notes.py` | bakes `curation/sense_descriptions.tsv` + `curation/similarity_groups.tsv` into the asset's `vocab_sense_note` / `vocab_similarity_member` tables. Fail-closed; meaning rows are edges closed into connected components (flat, all-pairwise pages); member rows and group headers carry curated examples. Rules: `curation/SIMILAR_WORDS_RULES.md`. |
| `apply_sense_transitivity.py` | inserts `curation/sense_transitivity.tsv` rows (vt/vi for senses the dictionary left untagged) into `vocab_sense_part_of_speech`. Fail-closed: refuses senses that already carry a transitivity code — re-tagging is a deliberate TSV edit. |
| `apply_transitivity_removals.py` | deletes `curation/transitivity_removals.tsv` rows (wrong vt/vi codes on mono-valent verbs) from `vocab_sense_part_of_speech`. Mirror of the add-only script. Fail-closed: every sense must exist, belong to its entry, carry the code, and keep at least one POS code afterwards; dry-run by default, `--apply` to write. |
| `apply_sense_additions.py` | applies `curation/sense_additions.tsv` (new senses for existing entries) + `curation/gloss_fixes.tsv` (append/replace gloss lines on existing senses) to a copy of the asset. Fail-closed: entries/senses must exist, new sense ids free, no sense_order collision, pos codes in vocab_entity, replace requires every existing gloss verbatim in the new list; dry-run by default, `--apply` to write. |
| `apply_data_removals.py` | applies `curation/sense_removals.tsv` + `curation/entry_removals.tsv` (judgment-based homophone contamination fixes) to a copy of the asset: deletes the listed senses/entries, their glosses/examples/POS rows, and — since `sentence_word` has no FK — the listed entries' sentence rows explicitly. Fail-closed: every id must exist in the asset, removed entries must not be referenced by similarity tables; dry-run by default, `--apply` to write. |
| `apply_entity_additions.py` | inserts `curation/entity_additions.tsv` rows (missing `vocab_entity` label rows for POS codes the senses already use — an unlabeled code renders as no gray POS line) into the label table. Additive only, never touches sense rows; fail-closed: refuses names that already exist, explanations must be single-line; dry-run by default, `--apply` to write. |
| `apply_sentence_additions.py` | inserts `curation/sentence_additions.tsv` rows (hand-written example sentences for words with zero corpus coverage) into `sentence` + `sentence_word` + `vocab_sense_example`. Tatoeba ids auto-assigned continuing the reserved 90000000+ range, score fixed. Fail-closed: entry/sense must exist and belong together, surface must occur in the sentence, furigana JSON must concatenate to the sentence exactly, sentence text must be new; dry-run by default, `--apply` to write. |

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

## Build speed

Minification (R8 + resource shrinking) is removed project-wide — every
release build skips it, so a warm build with a code change is ~20 s and the
APK is ~60 MB (functionally identical to a minified one). lintVital still
runs as the release gate; skip it with `-x lintVitalFdroidRelease` if ever
needed.

- `-PkanjiDojoAndroidOnly` — drops the `:desktopApp` module and core's jvm
  target from the build entirely; use when iterating Android-only.
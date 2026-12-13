# data — local data workspace

Build inputs and workspace files for the dictionary data assets. Everything
here is git-ignored except this README — the files are regenerable or
personal and must never be committed or pushed.

## Contents

- `JmdictFurigana.json` (31 MB) — kanji→reading dictionary (furigana
  source); re-downloadable from upstream.
- `user_data_prefill.db` (7.2 MB) — deck snapshot (`vocab_deck_entry` →
  `deck_map`: surface→word_id); the default `--deck-db` for
  `scripts/asset_check.py`. **Personal data** — derived from the user's
  device; rebuild via `scripts/manage_dict.py backfill-word-ids`.

## The shipped asset

The dictionary asset is NOT duplicated here — its single source of truth is
`core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN.sql`
(`*.sql` is git-ignored), and `PrepareAssetsTask` prunes any file that does
not match `AppDataDatabaseVersion`.

Current: **v58** — curation: similarity group. Adds the 評価/評判
"reputation" group: 2 sense descriptions + 1 meaning edge, baked via
`scripts/bake_similarity_notes.py` from `curation/sense_descriptions.tsv` +
`curation/similarity_groups.tsv`. 評価 32921 (evaluation) pairs with 評判
32926 (reputation) on the shared "how something is regarded" axis; the
praise (32922), rumor (32927), and fame (32928) senses stay out.

Version history lives in the git history — this file tracks only the
current version.

Tooling lives in `scripts/` — see `scripts/README.md` for the ship workflow.
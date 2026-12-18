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

Current: **v61** — sense-level similarity. The old denormalized similarity
tables were replaced by two overlay tables merged from
`curation/similarity_data.sql`: `similar_sense` (cross-entry sense-pair
edges) + `sense_note` (per-sense description + example). The app computes
the Similar meanings groups at runtime (connected components); see
`curation/SIMILAR_WORDS_RULES.md`.

Version history lives in the git history — this file tracks only the
current version.

Tooling lives in `scripts/` — see `scripts/README.md` for the ship workflow.
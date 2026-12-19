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
`core/src/commonMain/composeResources/files/` (`*.sql` is git-ignored); see
`scripts/README.md` for the ship workflow and the similarity-data design
(`curation/SIMILAR_WORDS_RULES.md`).
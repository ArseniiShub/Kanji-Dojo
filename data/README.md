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

Current: **v56** — curation: hand-written example sentences. Adds 7
sentences (one per sense) for かまど (竈/竃), 簡易, 用水 — words with zero
corpus coverage (no sentence links AND no occurrence in any baked sentence
text). Linked through both the curated tier (`vocab_sense_example`) and the
lemma tier (`sentence_word`); ids continue the reserved 90000000+ range.
Source: `curation/sentence_additions.tsv`, applied via
`scripts/apply_sentence_additions.py`.

Version history lives in the git history — this file tracks only the
current version.

Tooling lives in `scripts/` — see `scripts/README.md` for the ship workflow.
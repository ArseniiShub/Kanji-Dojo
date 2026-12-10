# data — local data workspace

Build inputs and workspace files for the dictionary data assets, merged from
the former standalone `kanjidojodata/` folder (2026-12-09) so tooling, docs
and inputs live in one place. Everything here is git-ignored except this
README — the files are regenerable or personal and must never be committed
or pushed.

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

Current: **v32** (app 2.2.4, `user_version` 32) — the Tatoeba
example-sentence corpus (`sentence` 97,770 rows + `sentence_word` lemma
index 504,914 rows) linked through curated `vocab_sense_example` rows
(20,674); the app surfaces sentences under a word via its
LEMMA → CURATED → SURFACE policy. Curation in `curation/` also drives the
info screen: sense display order (`vocab_sense.sense_order`), vulgar
register marks, deck/non-deck kanji restrictions, and `vocab_similarity_note`
— hand-written difference notes for the "Similar words" section (34 notes
across 7 words), baked by `scripts/bake_similarity_notes.py`.

Tooling lives in `scripts/` — see `scripts/README.md` for the ship workflow.

## Reverted work

The sense-level sentence experiment (data v25–v28, app v2.3.0–v2.4.1) was
reverted 2026-12-09: its assets, the sentence-analysis workspace and the raw
upstream sources (JMdict/Tatoeba/kaikki dumps, re-downloadable if ever
needed) were deleted. The reverted commits survive only in the git reflog.

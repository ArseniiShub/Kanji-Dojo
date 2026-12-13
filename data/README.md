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

Current: **v41** — flat similarity groups: the bake treats meaning rows as
edges and groups as connected components, so every member's page lists every
other member of the group (all-pairwise, no star/leader structure); every
member row carries examples, falling back to the member's own from its first
curated row when the pair itself is not curated.

v40 (app 2.2.6, `user_version` 40) — dictionary repair: the
v35+ entry-splitting pipeline re-keyed ~10.6k entries into the reserved
9000000+ range but left `letter_vocab_example` pointing at the dropped ids
(8.8k orphaned rows — `getWordExamples` crashed on them, killing the practice
scope and freezing the practice screen). v40 remaps every orphaned example
row onto its split successor (candidates matched by the row's own
kanji/kana surfaces, disambiguated by gloss overlap with the pre-split entry,
exact duplicates dropped); no other table changed. v38–v39 carried the
two-section similarity rework: the word info screen's "Homophones" section is
mechanical (every dictionary entry sharing the viewed word's kana reading,
derived at runtime, not baked), and the "Similar meanings" section holds
curated sense groups (`vocab_similarity_member`) headed by one sense of the
word plus its curated description (`vocab_sense_note`, keyed per word+sense),
including the stopping group (止める/留める/食い止める【とめる】, 引き止める,
止める/辞める【やめる】). The Tatoeba
example-sentence corpus (`sentence` rows + the `sentence_word` lemma index)
linked through curated `vocab_sense_example` rows is unchanged; the app
surfaces sentences under a word via its CURATED → LEMMA → SURFACE policy.
Curation in `curation/` also drives the info screen: sense display order
(`vocab_sense.sense_order`), vulgar register marks, deck/non-deck kanji
restrictions, and the similarity content — baked by
`scripts/bake_similarity_notes.py`.

Tooling lives in `scripts/` — see `scripts/README.md` for the ship workflow.

## Reverted work

The sense-level sentence experiment (data v25–v28, app v2.3.0–v2.4.1) was
reverted 2026-12-09: its assets, the sentence-analysis workspace and the raw
upstream sources (JMdict/Tatoeba/kaikki dumps, re-downloadable if ever
needed) were deleted. The reverted commits survive only in the git reflog.

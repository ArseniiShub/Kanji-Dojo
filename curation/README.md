# Sense curation data

Hand-curated sense display order and register marks for multi-sense words,
kanji restrictions for non-deck entries, and Similar-meanings group
content. Produced by reading every sense of every multi-sense word and
judging it against the data (JMdict-derived asset).

Only *changed* words appear in the override files; untouched words keep
the JMdict row order shipped in the asset.

## Files

### `sense_order_overrides.tsv` / `sense_order_overrides_nondeck.tsv`

```
word_id<TAB>sense_id<TAB>rank
```

- `word_id` — `vocab_word.rowid`; `sense_id` — `vocab_sense.rowid`
  (rowids per the v25-extraction baseline).
- `rank` — 1-based display position. Every listed word has a FULL 1..N
  coverage of all its senses (partial coverage is invalid).
- Absence of a word = keep baseline (asset rowid) order.
- The `nondeck` file covers multi-sense words OUTSIDE the deck. Re-ranking
  rule: a field-tagged narrow technical sub-sense is promoted only when it
  buries the dominant everyday/general untagged sense (e.g. リピーター
  repeater-first, 和 math-sum-first). Frequency-only judgments,
  figurative-first orders, field-core-literal-first orders, and
  archaic/obs/hist-last orders are all kept as-is.

### `sense_register_marks.tsv`

```
word_id<TAB>sense_id<TAB>slang|vulgar
```

- Marks ONLY senses that do not already carry a `sl`, `net-sl`, or `vulg`
  tag in `vocab_sense_miscellaneous`. Senses that already carry such tags
  never appear here.

### `sense_kanji_restrictions.tsv`

```
word_id<TAB>sense_id<TAB>restrict_to
```

- Kanji-spelling restriction for multi-spelling entries OUTSIDE the deck
  (the deck-internal equivalents were baked into the asset).
- `restrict_to` — exact `vocab_kanji_element.reading` string (incl.
  okurigana); the sense is shown only for cards using that spelling.
- Policy: a restriction is added only when senses map cleanly 1:1 to
  distinct spellings (e.g. 適う/敵う/叶う). Orthographic-variant entries
  keep all senses on all spellings; ambiguous overlaps and multi-spelling
  senses are left untouched; existing restrictions are never modified.

### Similar-meanings groups

- `sense_descriptions.tsv` — one curated description per (word, sense),
  shown as the group header on the word's own page and as the member row
  inside other words' groups.
- `similarity_groups.tsv` — similar-sense pairs; the bake mirrors each
  onto both words' pages and merges rows sharing a (word, sense) into one
  group. The "Homophones" section is not curated — the app derives it
  mechanically from the dictionary.
- Formats, content rules and workflow: `SIMILAR_WORDS_RULES.md`. The TSVs
  themselves are the source of truth for what is curated.

## Curation policy

Baseline is JMdict row order; a sense is re-ranked only on a clear tier
violation. Tier order: common/modern senses first, specialized senses
(field/dialect/register) in the middle, archaic/obsolete/dated/rare/hist/
poetic senses last. Refinements applied consistently:

- A `hist`-tagged sense that IS the word's central meaning stays first.
- Register-only differences (col/fam/hum/derog/pol/hon/euph) never justify
  re-ranking, and never justify a register mark.
- A slang sense sitting mid-list among other derived senses stays put.
- Sexual-but-not-crude senses (clinical, euphemistic, literary) get no
  mark; slang ≠ colloquial; borderline cases are left unmarked.
- A mark is added when a sense's gloss contains a clearly profane, crude,
  or scatological term and lacks a slang/vulgar tag.

## Provenance

- Worksets extracted deterministically from asset v25 + the deck backup
  (`vocab_deck_entry`); every word and sense was read and judged
  individually.
- Validation: ranks are exactly 1..N per word, full sense coverage, marks
  only on untagged senses, no card loses all senses, kana-only cards
  untouched (scripts: `verify_ordering.py`, `verify_restrictions.py`).

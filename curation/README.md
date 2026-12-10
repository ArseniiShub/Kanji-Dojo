# Sense curation data

Hand-curated sense display order and register marks for multi-sense words,
kanji restrictions for non-deck entries, and Similar-words difference notes.
Produced by reading every sense of every multi-sense word and judging it
against the data (JMdict-derived asset).

## Scope

- 2,642 multi-sense deck words / 9,117 senses reviewed in full.
- 7,396 multi-sense non-deck words / 18,419 senses reviewed in full
  (ordering pass, completed 2026-12).
- Only *changed* words appear in the override files; untouched words keep
  the JMdict row order shipped in the asset.

## Files

### `sense_order_overrides.tsv`

```
word_id<TAB>sense_id<TAB>rank
```

- `word_id` — `vocab_word.rowid` (asset `kanji-dojo-data-base-v25.sql`).
- `sense_id` — `vocab_sense.rowid`.
- `rank` — 1-based display position. Every listed word has a FULL
  1..N coverage of all its senses (partial coverage is invalid).
- Absence of a word = keep baseline (asset rowid) order.

### `sense_order_overrides_nondeck.tsv`

Same format as `sense_order_overrides.tsv`, but for multi-sense words
OUTSIDE the deck.

- Scope: 7,396 non-deck multi-sense entries / 18,419 senses reviewed in
  full on 2026-12; yield 18 rows (8 entries: イーグル, エレキ,
  ステレオタイプ, コースター, リピーター, レトート, 運動神経, 和).
- Re-ranking rule: a field-tagged narrow technical sub-sense is promoted
  only when it buries the dominant everyday/general untagged sense
  (e.g. リピーター repeater-first, 和 math-sum-first). Frequency-only
  judgments, figurative-first orders, field-core-literal-first orders, and
  archaic/obs/hist-last orders are all kept as-is.

### `sense_register_marks.tsv`

```
word_id<TAB>sense_id<TAB>slang|vulgar
```

- Marks ONLY senses that do not already carry a `sl`, `net-sl`, or `vulg`
  tag in `vocab_sense_miscellaneous`. Senses that already carry such tags
  never appear here.
- Current content: 2 vulgar marks (1199350 s10740, 1258330 s15382).

### `sense_kanji_restrictions.tsv`

```
word_id<TAB>sense_id<TAB>restrict_to
```

- Kanji-spelling restriction for multi-spelling entries OUTSIDE the deck
  (the deck-internal equivalents were baked into asset v25).
- `restrict_to` — exact `vocab_kanji_element.reading` string (incl.
  okurigana); the sense is shown only for cards using that spelling.
- Policy: a restriction is added only when senses map cleanly 1:1 to
  distinct spellings (e.g. 適う/敵う/叶う). Orthographic-variant entries
  keep all senses on all spellings; ambiguous overlaps and multi-spelling
  senses are left untouched; existing restrictions are never modified.
- Scope: 2,552 multi-sense non-deck entries / 8,959 sense lines reviewed
  in full on 2026-12; yield 5 rows (2 entries: かなう, かなえる).

### `similarity_differences.tsv`

```
entry_id<TAB>similar_entry_id<TAB>variant_form<TAB>rank<TAB>note<TAB>examples<TAB>sense_id
```

- Hand-written difference notes shown in the word info screen's
  "Similar words" section (collapsed by default, right before Sentences).
- `entry_id` — `vocab_entry.id` of the word being viewed.
- `similar_entry_id` — for a cross-word note, the `vocab_entry.id` of the
  similar word; for a same-word spelling-variant note it equals `entry_id`.
- `variant_form` — non-empty marks a SAME-word spelling-variant note (the
  app shows that kanji form); empty for a cross-word note.
- `rank` — 1-based display order within the word (cross-word notes first,
  variant rows last; contiguous 1..N).
- `note` — the difference text; a literal `\n` marker puts the contrast
  clause on its own line; no tabs, no apostrophes.
- `examples` — comma-separated example phrases using the word's own
  reading.
- `sense_id` — the sense whose glosses form the row's headline; cross-word
  rows point at the similar entry, variant rows at the viewed entry
  (validated by the bake script).
- Full content rules (factual-differences-only, transitivity rule, no
  origin info, example-reading rule, iteration workflow): see
  `SIMILAR_WORDS_RULES.md`.
- Only curated words get a section; it grows group by group (current:
  34 notes across 7 words in asset v32 — のぼる 6, のせる 2, 変える 5,
  変わる 6, 硬い 6, 難い 4, 状況 5).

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

- Workset extracted deterministically from asset v25 + the deck backup
  (`vocab_deck_entry`) on 2026-12; every word and sense was read and judged
  individually.
- Validation: ranks are exactly 1..N per word, full sense coverage, marks
  only on untagged senses, no card loses all senses, kana-only cards
  untouched (scripts: `verify_ordering.py`, `verify_restrictions.py`).

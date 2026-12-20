# curation

The dictionary data itself lives in `data/dict/` (text SQL in git) — see
`data/README.md` and `scripts/README.md`. What remains here:

- `words_without_examples.tsv` — worklist (NOT a script input): the
  (entry_id, reading) pairs left with zero example sentences by the
  one-time conversion from the corpus search (~44k pairs, recorded before
  sentences became matched per entry — an entry counts as covered once
  any of its readings has sentences). Curating a sentence for one of
  them means adding rows to `data/dict/sentence.sql` and
  `data/dict/vocab_word_example.sql`.
- `SIMILAR_WORDS_RULES.md` — rules for the Similar-meanings groups
  (`data/dict/similar_sense.sql` + `sense_note.sql`).
- `TODO.md` — deferred dictionary fixes.

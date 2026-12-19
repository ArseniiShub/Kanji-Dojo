# Similar words — instruction file

**State: shipped.** Curated data lives in `data/dict/similar_sense.sql`
and `data/dict/sense_note.sql` — git-tracked text SQL, the dictionary's
source of truth. Edit the rows by hand, then `scripts/build_asset.py`
regenerates the asset.

## Responsibility split — similarity is cross-entry only

- **Homophones** (mechanical): same reading, different entries.
- **Sense restrictions** (`vocab_sense_kanji_restriction`): same entry,
  different spellings — which sense belongs to which spelling. Each card
  already shows only its own spelling's senses, so same-entry differences
  are stored and enforced by the data.
- **Similar meanings** (curated): gather words with similar meaning
  REGARDLESS of reading, so the user can quickly tell them apart — the
  only place human judgment adds what the data does not already encode.

Never group same-entry spellings — restrictions already do that job.

## Design (for rewiring)

Similarity is an overlay on `vocab_sense.id` — two tables, zero changes to
the dictionary tables:

    similar_sense(a_sense_id, b_sense_id)         -- undirected edge, stored once (a<b);
                                                    endpoints must belong to different entries
    sense_note(sense_id PK, description, example) -- one curated note per sense

- Groups = connected components of edges, computed at runtime (tiny graph);
  on a word's page, each of its senses touching an edge heads a group.
- Member row: sense → entry → word. Spelling = the sense's single kanji
  restriction, else the entry's first spelling — so a restricted sense of a
  merged entry shows its own spelling, not the first one.
- Placement: rows live in the dictionary asset's tables (real FKs, one
  DB, existing verify gate).

## Curation rules

- Meaning decides, reading never does. Groups flat: every member shows
  every other member.
- vt pages compare only to vt, vi only to vi; mixed vi+vt entries excluded.
- Examples must use the word's own reading.
- Notes: factual nuance only — no definitions, no origin info, no
  references to other words, no apostrophes, single-line. One note per
  sense, working as both group header and member row.
- The user's judgment decides every group — never bake an unconfirmed one.

## Quirks

- Some senses carry curated vt/vi codes (`vocab_sense_part_of_speech`);
  untagged senses — judge by hand, never assume intransitive.
- Git: commit locally when complete; never push without explicit approval.

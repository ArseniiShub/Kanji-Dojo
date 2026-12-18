# Similar words — instruction file

**State: shipped (v61+).** Curated data lives in `curation/similarity_data.sql`
(force-added to git — `*.sql` is otherwise ignored; the only copy of the
curated content) and is merged into the dictionary asset at build time. The
app reads the tables from the asset; the standalone file is the curation
source only. No curation tooling exists (TSVs + bake deleted) — edit the
SQL by hand.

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
- Placement: merge into the dictionary asset at build time (real FKs, one
  DB, existing verify gate); the standalone file remains the curation
  source.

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

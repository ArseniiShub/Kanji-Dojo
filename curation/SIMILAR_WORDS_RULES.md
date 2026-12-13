# Similar words curation — rules of the road

Companions to `sense_descriptions.tsv` (3 fields), `similarity_groups.tsv`
(meaning rows: 7 fields) and `scripts/bake_similarity_notes.py`
(fail-closed bake).

The word info screen has TWO sibling sections:

1. **Homophones** — mechanical, NOT curated: the app derives it at runtime —
   every dictionary entry sharing the viewed word's kana reading.
2. **Similar meanings** — curated groups. Each group is headed by one sense
   of the viewed word (gloss + curated description + that sense's examples),
   then one row per other word in the group. One word can sit in multiple
   groups.

## 1. Note content rules (the user's standards)

- Factual nuance only — NO recommendations, NO origin info. Style facts are
  fine ("Literary and formal, and not a plain verb"). Describe noun rows as
  "A noun for X … and not a plain verb".
- Notes must not repeat the definition. State the nuance, the contrast, what
  the word is never used for.
- No apostrophes / single quotes anywhere in notes or examples.
- No references to other words. State the word's own facts — object type,
  register, grammar — and let the contrast emerge from the rows beside it.
- One description per (word, sense) (`sense_descriptions.tsv`), keyed by
  entry_id + sense_id. The same description heads the word's own group AND
  shows as its member row inside other words' groups — it must work in both
  roles.
- Descriptions and examples are single-line text — no `\n` markers.
- No filler lines, no version-history comments in code or TSV.

## 2. Word-selection rules

- **Reading is completely irrelevant to grouping — only meaning matters.**
  Same-reading words SHOULD join a group when they share a meaning (留める
  joins 止める【とめる】); same-reading words with different meanings
  (暑い/熱い/厚い) are not sense-group members — they surface in the
  mechanical Homophones section instead.
- **Transitivity is the BIG distinction.** vt pages compare only to vt, vi
  only to vi. Never mix. Mixed vi+vt entries (化する/化す) are excluded from
  both.
- **Groups are flat: every member shows every other member.** Meaning rows
  are edges; the bake closes them into connected components. No
  star/leader structure.
- **Noun / suru-verb rows are fine** (上昇, 変化, 変更).
- **Examples must use the word's own reading.** On-yomi compounds are wrong
  under a kun-yomi row (use 塔に登る, not 上京).
- **Candidate selection is knowledge-first, then mechanical, then merged.**
  List candidates from knowledge by sense axis; verify each mechanically
  (entry, senses, POS, form restrictions); run a gloss sweep as a generator,
  not a judge; evaluate every candidate against the rules above. Do not
  lazily pick the obvious few — omissions get called out.

## 3. TSV formats

### `curation/sense_descriptions.tsv` (3 fields)

```
entry_id<TAB>sense_id<TAB>description
```

- One description per (word, sense). Every (entry, sense) a meaning row
  references — as group sense or member sense — needs a row; the bake fails
  closed on missing descriptions and reports (without failing) unreferenced
  ones.

### `curation/similarity_groups.tsv` (meaning rows only)

```
meaning<TAB>entry_a<TAB>sense_a<TAB>entry_b<TAB>sense_b<TAB>example_a<TAB>example_b
```

- A similar-SENSE pair — an edge between sense_a (a sense of A) and sense_b
  (a sense of B). Never hand-write both directions; the bake mirrors and
  closes edges into components.
- `sense_a` must be a sense of entry_a, `sense_b` a sense of entry_b;
  `entry_a` must differ from entry_b.
- Examples: every member row carries the direct pair's examples (falling
  back to the member's own from its first curated row); the group header
  carries the group sense's own first curated example, stored as
  `group_examples` on every row of the group.
- Reading rows are obsolete: the bake rejects them (Homophones is
  mechanical).

The bake is fail-closed: every entry/sense must exist and belong to the
right entry, examples must be non-empty, every referenced (entry, sense)
must have a description.

## 4. Workflow

1. Gather candidates and validate them, THEN get the user's confirmation —
   never bake an unconfirmed group.
2. Edit the TSV(s).
3. Bake: dry-run, then `--version N --apply` with N pinned by
   `AppDataDatabaseVersion` (`buildSrc/src/main/kotlin/AppAssets.kt`); `mv`
   over the git-ignored asset in
   `core/src/commonMain/composeResources/files/`; `asset_check.py verify`.
4. Ship per `scripts/README.md` (bump, purge stale sql, build, verify the
   APK asset hash, copy to `publish/`, commit). A version already imported
   by a device DB must NOT be re-baked under the same number — bump instead.

## 5. Verification

- Mechanical gates: bake dry-run report, `scripts/asset_check.py verify`,
  APK asset hash vs the baked file.
- On-device: the emulator (its window on :0 is visible to the user). Reach a
  word page: 語 tab → deck row → overflow → Details → card. Vocab search
  only returns deck words, so insert a deck card via a user_data sqlite edit
  (force-stop the app first) for words search can't reach; adb cannot type
  Japanese.
- The public data repo is READ-ONLY; nothing is pushed without the user's
  explicit say-so.

## 6. Standing decisions and quirks

- The TSVs are the single source of truth for what is curated. Do NOT mirror
  group lists or per-round exclusion history in this document — adding a
  group must not require editing it. Rationale for past decisions lives in
  the git history of the curation commits.
- 難い【かたい】 has no curated sense groups per user request; it still
  surfaces under 硬い in the mechanical Homophones section (dictionary fact,
  not curation).
- Data quirk (do NOT "fix"): the dictionary reads 替わる/代わる/換わる as
  かわる — a homophone of 変わる かわる; there is no かわわる reading
  anywhere in the asset.
- Transitivity: some deck verb senses carry curated vt/vi codes in
  `vocab_sense_part_of_speech` (source `curation/sense_transitivity.tsv`,
  applied via `scripts/apply_sense_transitivity.py`). Untagged senses keep
  no valency claim — judge them by hand, never assume intransitive.
- Git: curation changes get committed locally when complete (never push
  without explicit user approval). The data asset is git-ignored — rebuilt
  from the TSVs via `scripts/bake_similarity_notes.py`.
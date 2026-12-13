# Similar words curation — rules of the road

Everything learned curating the word info screen's similarity content, so any
session can pick up and continue. Companions to `sense_descriptions.tsv`
(3 fields), `similarity_groups.tsv` (meaning rows: 7 fields) and
`scripts/bake_similarity_notes.py` (fail-closed bake).

The word info screen has TWO sibling sections at the Letters/Decks level:

1. **Homophones** — mechanical, NOT curated. The app derives it at runtime:
   every dictionary entry sharing the viewed word's kana reading, as plain
   rows (no descriptions). Curation never touches it.
2. **Similar meanings** — curated. Similar-meaning groups: each group is
   headed by one sense of the viewed word (its gloss) plus that sense's
   curated description, then one row per other word in the group (its word +
   sense + description + examples). One word can sit in multiple groups.

## 1. Note content rules (the user's standards)

- **Factual differences only — NO recommendations, NO origin info.**
  "A safe default when in doubt" was rejected as "crap"; "Sino-Japanese
  noun / suru-verb" was rejected. Style facts are fine ("Literary and
  formal, and not a plain verb"). Describe noun rows as "A noun for X …
  and not a plain verb".
- **Notes must not repeat the definition.** State the nuance, the contrast,
  what the word is never used for.
- **No apostrophes / single quotes** anywhere in notes or examples.
- **No references to other words.** Each word has its own page and
  description; naming a sibling in a description is redundant. State the
  word's own facts — object type, register, grammar — and let the contrast
  emerge from the rows beside it.
- **One description per (word, sense)** (`sense_descriptions.tsv`), keyed by
  entry_id + sense_id. The same description heads the word's own group AND
  shows as its member row inside other words' groups — it must work in both
  roles: it describes the word's sense in the group's context, telling the
  word apart from the other members.
- Descriptions and examples are single-line text — no `\n` markers.
- Headline gloss = the curated sense's glosses joined with ", ", truncated
  at the line width — driven by the member row's `member_sense_id`, NOT the
  entry's first gloss. One line, `maxLines=1` + `TextOverflow.Ellipsis`.
- Examples on their own line (italic, `onSurface`, no "e.g." prefix); 8dp
  (`Dimens.SpacingMid`) top padding between headline and note.
- No filler lines, no version-history comments in code or TSV.

## 2. Word-selection rules

- **Transitivity is the BIG distinction.** vt pages compare only to vt,
  vi only to vi. Never mix. Mixed vi+vt entries (化する/化す) are excluded
  from both.
- **Grouping policy: a word joins a Similar-meanings group ONLY for
  similar-sense meaning.** Same-reading words CAN and SHOULD join the group
  when they share a meaning (留める joins 止める【とめる】 for the stopping
  sense). Same-reading words with DIFFERENT meanings (停める/泊める,
  暑い/熱い/厚い) are NOT sense-group members — they surface in the
  mechanical Homophones section instead.
- **Noun / suru-verb rows are fine** (上昇, 変化, 変更).
- **Examples must use the word's own reading.** On-yomi compounds are
  WRONG under a kun-yomi row (上京, 登校, 昇天 were rejected). Use
  塔に登る, 天に昇る, 階段を上る etc.
- **Candidate selection is knowledge-first, then mechanical, then merged.**
  List candidates from your own knowledge before touching the DB, by sense
  axis (catches derivational families, axis verbs, homophones); verify each
  mechanically (entry, senses, POS, form restrictions); run the gloss
  sweep (change/alter/transform/convert/replace/exchange/become/turn/
  vary/…); merge both lists and evaluate every candidate against the rules
  above. The sweep is a generator, not a judge — the knowledge list and the
  rules decide which rows are worth making. Do not lazily pick the obvious
  few; omissions get called out (替える, 変る, 変化 were).

## 3. TSV formats

### `curation/sense_descriptions.tsv` (3 fields)

```
entry_id<TAB>sense_id<TAB>description
```

- One description per (word, sense). Every (entry, sense) pair a meaning row
  in `similarity_groups.tsv` references — as a group sense or a member
  sense — needs a row. The bake fails closed on missing descriptions and
  reports (without failing) descriptions no meaning row references.
- Descriptions are baked into `vocab_sense_note` and shown as group headers
  and member rows alike.

### `curation/similarity_groups.tsv` (meaning rows only)

```
meaning<TAB>entry_a<TAB>sense_a<TAB>entry_b<TAB>sense_b<TAB>example_a<TAB>example_b
```

- A similar-SENSE pair. On A's page it joins the group headed by sense_a
  (a sense of A) as member B, with B's sense, description and example_b;
  the mirror puts A in the group headed by sense_b on B's page, with A's
  description, example_a and sense_a. Never hand-write the two directions.
- `sense_a` must be a sense of entry_a, `sense_b` a sense of entry_b.
  `entry_a` must differ from `entry_b`.
- Rows sharing the same (entry, sense) MERGE into one group on that word's
  page — curate one pair per member; the bake aggregates.
- Reading rows are obsolete: the bake rejects them (the Homophones section
  is mechanical).

The bake is fail-closed: every entry/sense must exist and belong to the
right entry, examples must be non-empty, every referenced (entry, sense)
must have a description. Dry-run first, `--apply`.

## 4. Iteration workflow

1. Edit the TSV(s).
2. Bake in place:
   `python3 scripts/bake_similarity_notes.py <asset> /tmp/opencode/vN-new.sql --version N --apply`
   with N pinned by `AppDataDatabaseVersion` in
   `buildSrc/src/main/kotlin/AppAssets.kt`; then `mv` over
   `core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN.sql`
   (git-ignored).
3. Rebuild and launch the desktop app to verify (see §5):
   `./gradlew :desktopApp:packageDistributionForCurrentOS`, then run
   `desktopApp/build/compose/binaries/main/app/Kanji Dojo/bin/Kanji Dojo`.
   The app replaces the dictionary DB from the asset on a `user_version`
   mismatch, so the freshly baked data loads automatically.

Bumping N: purge stale `*vN-1.sql` from `core/build` + `app/build` before
release builds (Compose resource caching keeps deleted files alive); ship
commits update only `AppAssets.kt`, `AppVersion.kt`, `data/README.md`.
A version already imported by the user's desktop DB must NOT be re-baked
under the same number — the app would keep the stale DB; bump instead.

## 5. Verification environment

- Repo `/home/arsenii/ai/projects/kanjidojo`, branch `develop`. Public data
  repo is READ-ONLY. Nothing is pushed without the user's explicit say-so.
- Verification runs on the desktop (native) build: rebuild the distribution
  (`./gradlew :desktopApp:packageDistributionForCurrentOS`) and launch
  `desktopApp/build/compose/binaries/main/app/Kanji Dojo/bin/Kanji Dojo`.
  The app replaces the dictionary DB from the bundled asset on a
  `user_version` mismatch, so freshly baked data loads automatically.
- Reaching the sections under test: 語 tab → search the word (matches kanji,
  kana AND English glosses, substring) → open the word → expand the
  "Homophones" / "Similar meanings" sections. Section order: Senses →
  Letters → Decks → Homophones → Similar meanings → Sentences. The vocab
  search only returns words in the user's decks (Other / JLPT・N5..N2;
  membership in `vocab_deck_card.deck`); both sections are not deck-scoped.
- English-gloss search is fuzzy (e.g. "ride" matches 麒麟/誇り via
  "pride"); prefer a distinctive gloss ("transform") or a Japanese query.

## 6. Current state

- Similar-meaning groups: `noboru` (上る → 上がる/上昇/高まる), `kaeru`
  (変える → 替える/改める/変更/修正/直す), `kawaru` (変わる → 替わる/成る/
  変化/移り変わる/変じる/異なる), `katai-hard` (硬い → 厳しい/キツい under
  the hard-solid sense, 頑な under the stubborn sense — 硬い has two sense
  descriptions), `jookyo` (状況 → 事情/状態/情勢/有様/様子), `cold-adjectives`
  (寒い/冷たい/肌寒い/涼しい — all pairwise), `cooling-vi` (冷える ↔ 冷める),
  `cooling-vt` (冷ます ↔ 冷やす), `tomeru-yameru` (flat, all pairwise:
  止める【とめる】, 留める, 止める【やめる】, 辞める, 食い止める, 引き止める —
  all six in one group on every page; 止める is two independent entries,
  disambiguated by their furigana headlines).
- Homophones (mechanical, verified sets): 上る/登る/昇る【のぼる】,
  硬い/固い/堅い/緊い/乞丐/難い/下腿/癩【かたい】, 留める/止める/停める/泊める
  【とめる】, 暑い/熱い/厚い/篤い【あつい】, 乗せる/載せる【のせる】,
  張る/貼る/春【はる】.
- 難い【かたい】 has no curated sense groups per user request (its former
  難しい/ややこしい/キツい/苦しい group is gone; キツい keeps only its 硬い
  row); it still surfaces under 硬い in the mechanical Homophones section,
  which is dictionary fact, not curation.
- Exclusions (decided — do not re-curate): 凍る as a cross-row for 張る
  (the haru-variants group only); 冷ややか/冷淡 from the cold set (purely
  temperature adjectives); the freezing axis (凍る/凍える/悴む); direct
  vi↔vt pairs (冷める↔冷ます, 冷える↔冷やす — they restate the transitivity
  definition); 変る for 変わる; 態度/姿勢 for 状況 (attitude axis); 情況
  (same-meaning variant of 状況, no row); 態様/体たらく (not in the
  dictionary); 値上る as an example under 上る【のぼる】 (reading mismatch —
  ねあがる belongs to 上る【あがる】). 状況-adjacent sub-fields left uncured
  on purpose: course/outcome (顛末/成り行き/始末), the times (時勢/世相),
  physical surroundings (環境/周辺/周囲/近辺/近所).
- Data quirk (do NOT "fix"): the dictionary reads 替わる/代わる/換わる as
  かわる — a homophone of 変わる かわる; there is no かわわる reading
  anywhere in the asset. The 替わる note's "same reading" is correct.
- Git: curation changes get committed locally when complete (never push
  without explicit user approval). The data asset is git-ignored — rebuilt
  from the TSVs via `scripts/bake_similarity_notes.py`.
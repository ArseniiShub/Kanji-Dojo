# Similar words curation — rules of the road

Everything learned curating the "Similar words" section (word info screen),
so any session can pick up and continue. Companions to
`similarity_differences.tsv` (8 fields), `similarity_pairs.tsv` (11
fields) and `scripts/bake_similarity_notes.py` (fail-closed bake).

## 1. Note content rules (the user's standards)

- **Factual differences only — NO recommendations, NO origin info.**
  "A safe default when in doubt" was rejected as "crap"; "Sino-Japanese
  noun / suru-verb" was rejected. Style facts are fine ("A higher register
  than X, and not a plain verb"). Describe noun rows as "A noun for X …
  and not a plain verb".
- **Notes must not repeat the definition.** State the nuance, the contrast,
  what the word is never used for.
- **No apostrophes / single quotes** anywhere in notes or examples.
- **Refer to words in kanji, never ambiguous kana.** Exception: when a
  sense has no single spelling, the reading is the honest reference (the
  stubborn sense of かたい, not 硬い).
- **The note must name the kanji form the row actually displays** — the
  first `vocab_kanji_element.reading` in raw rowid order (what
  `findWords().first()` returns): 替える (not 代える), 替わる (not 代わる),
  異なる (not 異る), 成る, 変更. Mention alternative spellings in passing.
- **Pair notes are two blocks — one per word.** Both pages show the same
  two blocks verbatim in opposite order; the row leads with the block of
  the word it displays, so the opened word decides which block leads.
  Never hand-write the two directions.
- Differences-file notes: contrast clause on its own line via the literal
  `\n` marker in the TSV.
- Headline gloss = the curated sense's glosses joined with ", ", truncated
  at the line width — driven by the row's `sense_id`, NOT the entry's
  first gloss. One line, `maxLines=1` + `TextOverflow.Ellipsis`.
- Examples on their own line (italic, `onSurfaceVariant`, no "e.g."
  prefix); 8dp (`Dimens.SpacingMid`) top padding between headline and note.
- No filler lines, no version-history comments in code or TSV.

## 2. Word-selection rules

- **Transitivity is the BIG distinction.** vt pages compare only to vt,
  vi only to vi. Never mix. Mixed vi+vt entries (化する/化す) are excluded
  from both.
- **Grouping is by similar meaning or same reading — never by entry
  structure.** Whether words share a dictionary entry does not decide
  whether they are similar; it only decides how a row renders.
- **Same-reading homophones are natural contrasts** (替える for 変える【かえる】,
  替わる for 変わる【かわる】). Meaning similarity is the stronger signal,
  but a shared reading alone qualifies a word for the group.
- **Variant vs cross-word is a rendering detail, not a grouping rule.**
  Same-reading spellings that live in one entry (乗せる/載せる,
  留める/止める/停める) render as variant rows because there is only one
  page to put them on; the grouping is still by reading/meaning. A row is
  worth making only when the spellings differ in meaning — 乗せる/載せる
  yes; 変る for 変わる NO (same meaning, not helpful).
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

### `curation/similarity_differences.tsv` (8 fields)

```
entry_id<TAB>similar_entry_id<TAB>variant_form<TAB>rank<TAB>note<TAB>examples<TAB>sense_id<TAB>group
```

- `variant_form` — empty for cross-word notes; the kanji form for
  same-word variants (then `similar_entry_id` = `entry_id`).
- `rank` — 1..N contiguous per entry; cross-word notes first, variants last.
- `note` — literal `\n` marker becomes a real line break.
- `examples` — comma-separated phrases, no apostrophes.
- `sense_id` — cross rows: a sense of the SIMILAR entry; variant rows: a
  sense of the VIEWED entry. The bake validates ownership.
- `group` — cross rows sharing a group must be pairwise symmetric
  (A→B requires B→A in the same group; a reverse row in a different group
  does not count). Curation metadata — not stored in the database.
  Variant rows must not carry a group. One-way cross rows are not
  allowed: every comparison is grouped here or lives in the pairs file.

### `curation/similarity_pairs.tsv` (11 fields) — symmetric pairs

```
group<TAB>entry_a<TAB>entry_b<TAB>rank_a<TAB>rank_b<TAB>block_a<TAB>block_b<TAB>example_a<TAB>example_b<TAB>sense_a<TAB>sense_b
```

- One row per word pair; the bake expands it into two mirrored cross rows.
  The row on a page leads with that page word's block: A's page displays
  B (note = block_b + line break + block_a, example_b, sense_b); B's page
  displays A (note = block_a + line break + block_b, example_a, sense_a).
- `rank_a` / `rank_b` — each side's rank among the other rows on its page;
  ranks stay contiguous per entry, variant rows last.
- `example_a` / `sense_a` illustrate A and render on B's page; `example_b`
  / `sense_b` illustrate B and render on A's page.
- Blocks must be single-line text — no `\n` markers inside them (the bake
  joins them with a real break and rejects markers). Pair rows must carry
  a group; `entry_a` must differ from `entry_b`.

The bake is fail-closed: every entry/sense must exist and belong to the
right entry, variant forms must be real kanji, ranks unique + contiguous
per entry, notes non-empty, groups symmetric. Dry-run first, `--apply`.

## 4. Iteration workflow (DO NOT bump the data version)

1. Edit the TSV(s).
2. Bake in place:
   `python3 scripts/bake_similarity_notes.py <asset> /tmp/opencode/vN-new.sql --version N --apply`
   with N pinned by `AppDataDatabaseVersion` in
   `buildSrc/src/main/kotlin/AppAssets.kt`; then `mv` over
   `core/src/commonMain/composeResources/files/kanji-dojo-data-base-vN.sql`
   (git-ignored).
3. `./gradlew :app:assembleFdroidDebug` and
   `adb install -r app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk`.
4. Delete the device DB to force re-import:
   `adb shell "run-as ua.syt0r.kanji.fdroid.fixed.dev sh -c 'rm -f databases/kanji_data databases/kanji_data-shm databases/kanji_data-wal'"`
   (user data lives in a separate `user_data` DB — streak/decks preserved).
5. Relaunch: `adb shell am start -n ua.syt0r.kanji.fdroid.fixed.dev/ua.syt0r.kanji.presentation.screen.main.FdroidMainActivity`
6. Verify via `uiautomator dump /sdcard/ud.xml` (see §5).

Ship-time gotchas (when version DOES bump): purge stale `*vN.sql` from
`core/build` + `app/build` before release builds; ship commits update only
`AppAssets.kt`, `AppVersion.kt`, `data/README.md`.

## 5. Verification environment

- Repo `/home/arsenii/ai/projects/kanjidojo`, branch `develop`. Public data
  repo is READ-ONLY. Nothing is pushed without the user's explicit say-so.
- Verification is TEXT-only: the user cannot process images, and this model
  cannot read images either. One-line headlines are verified via node
  height (113px = one furigana line at density 2.625; the 8dp gap is 21px).
- Emulator: AVD `kanjidojo`; if down:
  `DISPLAY=:0 nohup /opt/android-sdk/emulator/emulator -avd kanjidojo -gpu swiftshader_indirect -no-snapshot -no-boot-anim > /tmp/opencode/emulator.log 2>&1 &`
  wait for `sys.boot_completed=1`. adb: `/opt/android-sdk/platform-tools/adb`.
- Package `ua.syt0r.kanji.fdroid.fixed.dev`; APK asset path inside:
  `assets/composeResources/ua.syt0r.kanji/files/kanji-dojo-data-base-vN.sql`
  (grep the binary for Japanese strings — `strings` is ASCII-only).
- Word screen navigation: 語 tab (435,2214) → search field (~y472; matches
  kanji, kana AND English glosses, substring) → tap the word row → scroll
  → tap the "Similar words (N)" header → dump. Section order: Senses →
  Letters → Decks → Similar words → Sentences. The vocab search only
  returns words in the user's decks (Other / JLPT・N5..N2; membership in
  `vocab_deck_card.deck`); the Similar-words section itself is not
  deck-scoped.
- English-gloss search is fuzzy (e.g. "ride" matches 麒麟/誇り via
  "pride"); prefer a distinctive gloss ("transform") or a Japanese query.
- `adb shell input text` CANNOT type Japanese. For Japanese queries use
  the UiAutomator2 route in `docs/emu-typing-uiautomator2.md`. GOTCHA:
  `uiautomator dump` HANGS while the u2 server runs — verify with the
  server's `GET /session/{sid}/source` instead, or tear it down first.
- Device-side SQL: `run-as ua.syt0r.kanji.fdroid.fixed.dev sqlite3
  databases/kanji_data '<query>'`.

## 6. Current state

- Pairs-file groups: `noboru` (のぼる ↔ 上がる/上昇/高まる), `kaeru`
  (変える ↔ 替える/改める/変更/修正/直す), `kawaru` (変わる ↔ 替わる/成る/
  変化/移り変わる/変じる/異なる), `katai-hard` (硬い ↔ 厳しい/キツい/頑な),
  `jookyo` (状況 ↔ 事情/状態/情勢/有様/様子), `tomeru` (留める/止める/停める).
  Spelling-variant sets are their own groups: `noboru-variants`
  (上る/登る/昇る), `noseru-variants` (乗せる/載せる), `katai-variants`
  (硬い/固い/堅い), `haru-variants` (張る/貼る) — the とめる pattern: once
  the spellings are separate words, variant comparisons are cross-word
  pairs, never variant rows.
- Differences-file groups: `atsui` (暑い/熱い/厚い), `cold-adjectives`
  (寒い/冷たい/肌寒い/涼しい — verbatim-identical core across pages, only
  the boundary clause varies), `cooling-vi` (冷める ↔ 冷える), `cooling-vt`
  (冷ます ↔ 冷やす). Every cross-word row is two-way; there are no
  one-way notes.
- Variant rows: none remain. The のぼる (登る/昇る/上る), 硬い (硬い/固い/
  堅い), のせる (乗せる/載せる), 張る (張る/貼る) variant rows became the
  `*-variants` pair groups above when their grouped entries were split into
  independent words. 緊い (a fourth 硬い variant) was never in the curated
  variant set, so it gets no rows — same meaning, not helpful (§2).
- Rows that pointed at a multi-spelling entry split into words now point at
  its primary spelling (the first kanji element, §1): 変更, 異なる, 状況,
  状態, 情勢, 移り変わる, 頑な, 肌寒い (single-sense batch); 上がる,
  替える, 改める, 変わる, 替わる, 成る, 硬い, 厳しい, 有様, 様子, 厚い,
  涼しい, 冷やす (multi-sense batch). Secondary variant pages inherit no
  rows — same meaning, not helpful (§2).
- 難い【かたい】 was removed from similarities entirely per user request:
  its former 難しい/ややこしい/キツい/苦しい group is gone; キツい keeps
  only its 硬い row, and the 難しい/ややこしい/苦しい pages have no
  Similar-words section.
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

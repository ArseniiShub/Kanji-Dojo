# Similar words curation — rules of the road

Everything learned curating the "Similar words" section (word info screen),
so any session can pick up and continue. Companion to
`similarity_differences.tsv` (7 fields) and `scripts/bake_similarity_notes.py`
(fail-closed bake).

## 1. Note content rules (the user's standards)

- **Factual differences only — NO recommendations.** "A safe default when in
  doubt" was rejected as "crap". Style facts are fine ("A higher register
  than X, and not a plain verb"); advice is not.
- **No origin/etymology info.** "Sino-Japanese noun / suru-verb" was
  rejected ("I do not care if it is sino japanese or not"). Describe noun
  rows as "A noun for X … and not a plain verb".
- **Notes must not repeat the definition.** State the nuance, the contrast,
  what the word is never used for.
- **No apostrophes / single quotes** anywhere in notes or examples.
- **No filler lines, no version-history comments** in code or TSV.
- **Refer to words in kanji, never ambiguous kana.**
- **The note must name the kanji form the row actually displays** — the
  first `vocab_kanji_element.reading` in raw rowid order (what
  `findWords().first()` returns): 替える (not 代える), 替わる (not 代わる),
  異なる (not 異る), 成る, 変更. Mention alternative spellings in passing
  ("also written 換える or 代える").
- Contrast clause on its own line via the literal `\n` marker in the TSV.
- Headline gloss = the curated sense's glosses joined with ", ", truncated
  at the line width — driven by the row's `sense_id`, NOT the entry's first
  gloss. One line, `maxLines=1` + `TextOverflow.Ellipsis`.
- Examples on their own line (italic, `onSurfaceVariant`, no "e.g."
  prefix); 8dp (`Dimens.SpacingMid`) top padding between headline and note.

## 2. Word-selection rules

- **Transitivity is the BIG distinction.** Transitive verb pages show
  comparisons only to transitive verbs; intransitive only to intransitive.
  Never mix. Mixed vi+vt entries (化する/化す) are excluded from both.
- **Meaning similarity matters more than matching readings.** Don't restrict
  to the same reading when choosing similar words (but same-reading
  homophones are natural contrasts: 替える for 変える【かえる】, 替わる for
  変わる【かわる】).
- **Variant rows (same entry) only when spellings differ in meaning** —
  乗せる/載せる yes; 変る for 変わる NO ("just a different spelling with
  absolutely the same meaning … is not really helpful").
- **Noun / suru-verb rows are fine** (上昇, 変化, 変更) — describe as "a
  noun for X … not a plain verb", no origin info.
- **Examples must use the word's own reading.** On-yomi compounds are
  WRONG as examples under a kun-yomi row: 上京 (じょうきょう), 登校・登壇
  (とうこう/とうたん), 昇天 (しょうてん) were all rejected. Use 塔に登る,
  天に昇る, 階段を上る etc.
- **Research the whole semantic field** — scan the DB by gloss keywords
  (change/alter/transform/convert/replace/exchange/become/turn/vary/…),
  filter by part of speech, verify senses + examples per candidate. Do not
  lazily pick the obvious few; the user will catch omissions (替える, 変る,
  変化 were all called out).

## 3. TSV format (`curation/similarity_differences.tsv`)

```
entry_id<TAB>similar_entry_id<TAB>variant_form<TAB>rank<TAB>note<TAB>examples<TAB>sense_id
```

- `variant_form` — empty for cross-word notes; the kanji form for
  same-word variant notes (then `similar_entry_id` = `entry_id`).
- `rank` — 1..N contiguous per entry; cross-word notes first, variant rows
  last (のぼる pattern: 1-3 cross-word, 4-6 variants).
- `note` — `\n` marker becomes a real line break (contrast clause).
- `examples` — comma-separated phrases, no apostrophes.
- `sense_id` — cross-word rows: a sense of the SIMILAR entry; variant rows:
  a sense of the VIEWED entry. The bake validates ownership; a mismatch
  aborts.
- The bake script (`scripts/bake_similarity_notes.py`) is fail-closed:
  dry-run first, then `--apply`. Ranks must be contiguous, senses must
  exist and belong to the right entry, variant forms must be real kanji of
  the entry, notes non-empty.

## 4. Iteration workflow (DO NOT bump the data version)

1. Edit `curation/similarity_differences.tsv`.
2. Bake in place:
   `python3 scripts/bake_similarity_notes.py <asset> /tmp/opencode/v32-new.sql --version 32 --apply`
   then `mv` over
   `core/src/commonMain/composeResources/files/kanji-dojo-data-base-v32.sql`
   (103MB, git-ignored, `user_version` pinned at 32 via
   `buildSrc/src/main/kotlin/AppAssets.kt: AppDataDatabaseVersion = 32`).
3. `./gradlew :app:assembleFdroidDebug`.
4. `adb install -r app/build/outputs/apk/fdroid/debug/app-fdroid-debug.apk`.
5. Delete the device DB to force re-import:
   `adb shell "run-as ua.syt0r.kanji.fdroid.fixed.dev sh -c 'rm -f databases/kanji_data databases/kanji_data-shm databases/kanji_data-wal'"`
   (user data lives in a separate `user_data` DB — streak/decks preserved).
6. Relaunch: `adb shell am start -n ua.syt0r.kanji.fdroid.fixed.dev/ua.syt0r.kanji.presentation.screen.main.FdroidMainActivity`
7. Verify via `uiautomator dump /sdcard/ud.xml` (see §5).

Ship-time gotchas (for later, when version DOES bump): purge stale
`*vN.sql` from `core/build` + `app/build` before release builds; ship
commits update only `AppAssets.kt`, `AppVersion.kt`, `data/README.md`.

## 5. Verification environment

- Repo `/home/arsenii/kanjidojo`, branch `develop`. Public data repo is
  READ-ONLY. Nothing is pushed without the user's explicit say-so.
- User verifies via `uiautomator dump` TEXT — they cannot process images,
  and this model cannot read images either. One-line headlines are verified
  via node height (113px = one furigana line at density 2.625; the 8dp gap
  measures 21px).
- Emulator: AVD `kanjidojo`; if down:
  `DISPLAY=:0 nohup /opt/android-sdk/emulator/emulator -avd kanjidojo -gpu swiftshader_indirect -no-snapshot -no-boot-anim > /tmp/opencode/emulator.log 2>&1 &`
  wait for `sys.boot_completed=1`. adb: `/opt/android-sdk/platform-tools/adb`.
- Package `ua.syt0r.kanji.fdroid.fixed.dev`; APK asset path inside:
  `assets/composeResources/ua.syt0r.kanji/files/kanji-dojo-data-base-v32.sql`
  (grep the binary for Japanese strings — `strings` is ASCII-only).
- Word screen navigation: 語 tab (435,2214) → search field (placeholder
  "Search by kanji, kana or meaning", ~y472; it matches kanji, kana AND
  English glosses, substring) → type query → tap the word row → scroll →
  tap the "Similar words (N)" header → dump.
- `adb shell input text` CANNOT type Japanese (NPE on kana — no keycode
  mapping; verified in `docs/emu-typing-uiautomator2.md`). For Japanese
  queries use the UiAutomator2 server route documented there: install the
  u2-server APKs, run `am instrument -w ...AppiumUiAutomator2Server` in the
  background, `adb forward tcp:6790 tcp:6790`, then POST
  `/session/{sid}/element/{eid}/value {"text":"…","replace":true}` to the
  EditText. GOTCHA: `uiautomator dump` HANGS while the u2 server runs (it
  holds the exclusive UiAutomation connection) — verify with the server's
  `GET /session/{sid}/source` instead, or tear the server down first.
- English-gloss search is substring-based and fuzzy-prone (e.g. "ride"
  matches 麒麟/誇り via "pride"); prefer a distinctive gloss ("transform")
  or a Japanese query.
- Word screen section order: Senses → Letters → Decks → Similar words →
  Sentences.
- Device-side SQL: `run-as ua.syt0r.kanji.fdroid.fixed.dev sqlite3
  databases/kanji_data '<query>'`.
- User-data backups (pre-reset):
  `/home/arsenii/kanji-dojo-user-data-backup-2026-12-9-pre-reset.db`,
  `/home/arsenii/kanji-dojo-backup-2026-12-9-23-59.zip`.

## 6. Current state (as of 2026-12-10)

- 56 notes baked into v32 across 18 words. Groups:
  - Original 7 (34 rows): のぼる 1352570 (6), のせる 1600270 (2),
    変える 1510650 (5), 変わる 1510790 (6), 硬い/固い/堅い 1257110 (6),
    難い 1582640 (4), 状況 1356700 (5).
  - あつい group (6 rows): 暑い 1343460 (2), 熱い 1467720 (2),
    厚い 1275320 (2) — each page lists the other two.
  - Cold group (16 rows), see below.
- 状況 1356700 core group (5 rows): 事情 1314010 (s19463), 状態 1356730
  (s22798), 情勢 1356320 (s22773), 有様 1541060 (s36497), 様子 1545820
  (s36776). Display form 状況 (情況 is a same-meaning variant, no row).
  態-words 態度/姿勢 excluded (attitude axis, not situation); 態様/体たらく
  not in dictionary. Adjacent sub-fields left uncured: course/outcome
  (顛末 1441380, 成り行き 1599700, 始末 1307620), the times (時勢 1316260,
  世相 1374110), physical surroundings (環境 1213280, 周辺 1331300, 周囲
  1331030, 近辺 1242530, 近所 1242350).
- Cold group (16 rows), split into two axes:
  - Temperature adjectives — unified set {寒い 1210360, 冷たい 1556730,
    肌寒い 1583660, 涼しい 1554370}: every page lists the other three
    (3 rows each), あつい-style. Row-words keep a verbatim-identical core
    across pages; only the boundary clause varies. Emotional-cold rows
    冷ややか 1602240 / 冷淡 1557150 were first added to the 冷たい page,
    then DROPPED per user decision (2026-12-10) to keep the set purely
    temperature adjectives. Freezing axis (凍る/凍える/悴む) dropped from
    scope in the same pass.
  - Cooling verbs — 2 pairs, 1 row per page: 冷める 1556750 <-> 冷える
    1556630 (vi pair; contrast = starting temperature, hot vs neutral),
    冷ます 1556740 <-> 冷やす 1556770 (vt pair; contrast = cool a liquid/
    food vs chill a feeling/fever). Direct vi/vt pairs (冷める<->冷ます,
    冷える<->冷やす) excluded — they restate the transitivity definition
    instead of teaching a distinction. Transitivity rule: vt pages compare
    only to vt, vi pages only to vi.
- Audit fixes already applied: 上昇 origin framing removed; 乗せる "cargo"
  error + 荷物を乗せる example fixed; 載せる contrast fixed; 登る/昇る/上る
  on-yomi examples replaced; 上る recommendation removed; 硬い page きつい
  note "a space that constricts" -> "a throat or chest that constricts"
  ( rooms/spaces are 窮屈, not キツい).
- Full re-analysis pass (2026-12-10), all 34 notes re-read against the
  dictionary; fixes: (1) 頑な note now "the stubborn sense of かたい", not
  硬い — the 硬い row presents 硬い as material hardness, and the entry-level
  stubborn sense s15290 has no single spelling, so the reading is the honest
  reference; (2) 硬い/固い/堅い variant rows each name their displayed form
  and drop "for texture only"/"material texture" (硬い = physical hardness);
  (3) 堅い headline "Strict or formal" -> "Formal or bookish" (s15291 is
  bookish/formal/stuffy — there is no strict sense); (4) のぼる 昇る "Natural
  or ceremonial upward motion" -> "Natural upward motion, or a solemn ascent
  to heaven" (ceremonial unsupported by the s22535 natural-process gloss).
- Data quirk (do NOT "fix"): this dictionary reads 替わる/代わる/換わる as
  かわる (entry 1590820), a homophone of 変わる かわる — there is no かわわる
  reading anywhere in the asset. The 替わる note's "same reading" is correct
  as far as the data goes.
- Deck-scoped search gotcha: the vocab search only returns words in the
  user's decks (grouped Other / JLPT・N5..N2). 難い【かたい】 (1582640) is
  an N1 word and the test device has no N1 deck, so its screen is
  UNREACHABLE via search there — verify it via device-DB query instead:
  `run-as <pkg> sqlite3 databases/kanji_data 'SELECT ... FROM
  vocab_similarity_note WHERE entry_id=1582640'`. Base-asset deck membership
  is in `vocab_deck_card.deck` (n1..n5, o1..o12).
- Git: curation changes get committed locally when complete (never push
  without explicit user approval). `develop` tracks `origin/develop`;
  as of 2026-12-10 it is a few commits ahead (あつい TSV, example style,
  cold group). The data asset itself is git-ignored — it is rebuilt from
  the TSV via `scripts/bake_similarity_notes.py`.
- Audit backlog (untouched): startup `runBlocking`, no Baseline Profile,
  compileSdk mismatch, CI keystore-secret decoding, no formatter/linter
  config.

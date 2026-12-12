#!/usr/bin/env python3
"""
Manage hand-crafted dictionary entries and manual deck words.

Commands:
  add-words SRC_ASSET ENTRIES.json DST.sql VERSION
      Merges hand-crafted dictionary entries into a new asset version.
      ENTRIES.json is a list of {id, k_ele:[{keb}], r_ele:[{reb, nokanji?}],
      pos:[...], misc:[...], gloss:[...], furigana:[[keb, reb, [{t,a?}...]]]}.
      misc carries JMdict miscellaneous tags (e.g. on-mim). Entry ids
      must live in the reserved range 9000000-9999999 and must not exist yet.
      Replicates Kanji-Dojo-Data's CompositeJMdictParser row construction
      (whole keb -> one kanji element, whole reb -> one kana element, English
      glosses with NULL language). After the merge, every keb/reb must resolve
      to the new entry via the app's reading-pair resolution, else the build
      fails (an unreachable entry is useless).

  backfill-word-ids USER_DB DICT_DB [--apply]
      Resolves word_id IS NULL on manual deck entries (the way the app's info
      screen does) so manual words become first-class dictionary words.
      Fail-closed: any unresolvable entry aborts the whole run. Dry-run by
      default; --apply writes.

  remap-word-ids USER_DB DICT_DB [--spec SPEC] [--apply]
      Re-resolves deck entries whose stored word_id no longer exists in the
      dictionary — e.g. after split_entries.py removes a merged entry, so the
      cards keep pointing at the right word. With --spec (a split spec), a card
      whose old word_id was a split entry lands on its own new word; without it
      (or for other stale cards) the reading-pair resolution picks the smallest
      entry. Fail-closed: any unresolvable entry aborts the whole run. Dry-run
      by default; --apply writes.

Workflow for a manual deck word that is not in JMdict:
  1. add-words ASSET entries.json ASSET_vN+1.sql N+1
  2. backfill-word-ids USER_DB ASSET_vN+1.sql --apply
  3. asset_check.py verify ASSET_vN+1.sql, then ship (bump
     AppDataDatabaseVersion, place the asset, build).

Word IS in JMdict but missing from the dictionary: parse it out of a JMdict
dump into the add-words entries.json format by hand (the bulk JMdict parser
was removed as obsolete tooling).
"""
import argparse
import json
import os
import shutil
import sqlite3
import sys

ENTRY_ID_MIN, ENTRY_ID_MAX = 9000000, 9999999  # hand-crafted dict entries

# ----------------------------------------------------------------------
def reading_pairs(dic, entry_id):
    """All (kanji, kana) reading pairs of an entry, as getDetailedWordInternal."""
    dic.execute(
        'SELECT element_id, reading FROM vocab_kanji_element WHERE entry_id=?',
        (entry_id,))
    kanji_elements = dic.fetchall()

    search_only = set()
    for element_id, reading in kanji_elements:
        dic.execute(
            'SELECT information FROM vocab_kanji_information WHERE element_id=?',
            (element_id,))
        if any(row[0] == 'sK' for row in dic.fetchall()):
            search_only.add(reading)

    dic.execute(
        """SELECT e.element_id, e.reading, r.restricted_kanji
           FROM vocab_kana_element e
           LEFT JOIN vocab_kana_restriction r ON r.element_id = e.element_id
           WHERE e.entry_id=?""", (entry_id,))
    kana_restrictions = {}
    for element_id, reading, restricted in dic.fetchall():
        kana_restrictions.setdefault((element_id, reading), set())
        if restricted:
            kana_restrictions[(element_id, reading)].add(restricted)

    pairs = []
    for _element_id, keb in kanji_elements:
        for (_kana_element_id, reb), restricted in kana_restrictions.items():
            if keb in search_only or not restricted or keb in restricted:
                pairs.append((keb, reb))
    pairs += [(None, reb) for (_element_id, reb) in kana_restrictions]
    return pairs


def sense_readings(dic, entry_id):
    """Per-sense reading lists after sense restrictions, or [] when senseless."""
    dic.execute('SELECT id FROM vocab_sense WHERE entry_id=?', (entry_id,))
    senses = [row[0] for row in dic.fetchall()]
    if not senses:
        return []
    pairs = reading_pairs(dic, entry_id)
    result = []
    for sense_id in senses:
        dic.execute(
            'SELECT reading FROM vocab_sense_kanji_restriction WHERE sense_id=?',
            (sense_id,))
        kanji_restrictions = {row[0] for row in dic.fetchall()}
        dic.execute(
            'SELECT reading FROM vocab_sense_kana_restriction WHERE sense_id=?',
            (sense_id,))
        kana_restrictions = {row[0] for row in dic.fetchall()}
        result.append([
            (kanji, kana) for (kanji, kana) in pairs
            if (not kanji_restrictions or kanji in kanji_restrictions)
            and (not kana_restrictions or kana in kana_restrictions)
        ])
    return result


def resolve_entry(dic, kanji_reading, kana_reading):
    """Entries whose senses contain a reading pair matching the deck word.
    `dic` must be a cursor (execute + fetchall)."""
    candidates = set()
    if kanji_reading:
        dic.execute(
            'SELECT entry_id FROM vocab_kanji_element WHERE reading=?',
            (kanji_reading,))
        candidates |= {row[0] for row in dic.fetchall()}
    if kana_reading:
        dic.execute(
            'SELECT entry_id FROM vocab_kana_element WHERE reading=?',
            (kana_reading,))
        candidates |= {row[0] for row in dic.fetchall()}

    matches = []
    for entry_id in sorted(candidates):
        for sense in sense_readings(dic, entry_id):
            if any((kanji_reading is None or pair_kanji == kanji_reading)
                   and pair_kana == kana_reading
                   for (pair_kanji, pair_kana) in sense):
                matches.append(entry_id)
                break
    return matches


def cmd_add_words(args):
    entries = json.load(open(args.entries, encoding='utf-8'))
    assert isinstance(entries, list) and entries, f'{args.entries}: expected a non-empty list'
    for e in entries:
        assert ENTRY_ID_MIN <= e['id'] <= ENTRY_ID_MAX, (
            f'entry {e["id"]}: hand-crafted entry ids must live in the reserved '
            f'range {ENTRY_ID_MIN}-{ENTRY_ID_MAX} (real dictionary ids top out '
            'around 5.75M, JMdict ent_seq around 1.6M)')
        assert e.get('gloss') and all(g.strip() for g in e['gloss']), \
            f'entry {e["id"]}: non-empty glosses required'
        assert e.get('r_ele'), f'entry {e["id"]}: at least one kana reading required'

    src = sqlite3.connect(args.src)
    existing = {row[0] for row in src.execute('SELECT id FROM vocab_entry')}
    dupes = [e['id'] for e in entries if e['id'] in existing]
    assert not dupes, f'entries already present: {dupes} — refusing to run'
    # shared element counter across both element tables (v17 script convention)
    elem_id = max(
        src.execute('SELECT COALESCE(MAX(element_id),0) FROM vocab_kanji_element').fetchone()[0],
        src.execute('SELECT COALESCE(MAX(element_id),0) FROM vocab_kana_element').fetchone()[0],
    )
    sense_id = src.execute('SELECT COALESCE(MAX(id),0) FROM vocab_sense').fetchone()[0]

    rows = {t: [] for t in [
        'vocab_entry', 'vocab_kanji_element', 'vocab_kana_element',
        'vocab_sense', 'vocab_sense_part_of_speech', 'vocab_sense_gloss',
        'vocab_sense_miscellaneous', 'vocab_furigana',
    ]}
    for e in entries:
        eid = e['id']
        rows['vocab_entry'].append((eid,))
        for ke in e.get('k_ele', []):
            elem_id += 1
            rows['vocab_kanji_element'].append((elem_id, eid, ke['keb'], None))
        for re_ in e['r_ele']:
            elem_id += 1
            rows['vocab_kana_element'].append(
                (elem_id, eid, re_['reb'], int(re_.get('nokanji', 0)), None))
        sense_id += 1
        # single-sense entries: rank 1, matching the shipped hand-crafted entries
        rows['vocab_sense'].append((sense_id, eid, 1))
        for pos in e.get('pos', []):
            rows['vocab_sense_part_of_speech'].append((sense_id, pos))
        for gloss in e['gloss']:
            # NULL language + empty-string type, matching every shipped gloss row
            rows['vocab_sense_gloss'].append((sense_id, gloss, None, ''))
        for misc in e.get('misc', []):
            rows['vocab_sense_miscellaneous'].append((sense_id, misc))
        for keb, reb, items in e.get('furigana', []):
            rows['vocab_furigana'].append((
                keb, reb, json.dumps(items, ensure_ascii=False, separators=(',', ':'))))

    counts_before = {t: src.execute(f'SELECT COUNT(*) FROM {t}').fetchone()[0] for t in rows}
    src.close()

    shutil.copyfile(args.src, args.dst)
    dst = sqlite3.connect(args.dst)
    try:
        dst.execute('BEGIN')
        for table, values in rows.items():
            if not values:
                continue
            cols = {
                'vocab_entry': '(id)',
                'vocab_kanji_element': '(element_id, entry_id, reading, priority)',
                'vocab_kana_element': '(element_id, entry_id, reading, no_kanji, priority)',
                'vocab_sense': '(id, entry_id, sense_order)',
                'vocab_sense_part_of_speech': '(sense_id, part_of_speech)',
                'vocab_sense_gloss': '(sense_id, gloss_text, language, type)',
                'vocab_sense_miscellaneous': '(sense_id, miscellaneous_info)',
                'vocab_furigana': '(text, reading, furigana)',
            }[table]
            ph = ','.join('?' * len(values[0]))
            dst.executemany(f'INSERT OR IGNORE INTO {table} {cols} VALUES ({ph})', values)
        dst.execute(f'PRAGMA user_version = {args.version}')
        dst.execute('COMMIT')
    except Exception:
        dst.execute('ROLLBACK')
        raise

    # verify every built row landed (INSERT OR IGNORE would hide collisions)
    mismatches = []
    for table, values in rows.items():
        delta = dst.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0] - counts_before[table]
        if delta != len(values):
            mismatches.append((table, len(values), delta))
    if mismatches:
        dst.close()
        raise SystemExit(f'ROW MISMATCH (insert dropped rows): {mismatches}')

    # self-check: reading-pair resolution must reach the new entries — an older claim on the reading would orphan them
    dic_cur = dst.cursor()
    failed = []
    for e in entries:
        kanji = e['k_ele'][0]['keb'] if e.get('k_ele') else None
        kana = e['r_ele'][0]['reb']
        matches = resolve_entry(dic_cur, kanji, kana)
        status = 'OK' if matches and matches[0] == e['id'] else f'FAIL (got {matches})'
        if not (matches and matches[0] == e['id']):
            failed.append(e['id'])
        print(f'  resolve {kanji or "-"} / {kana} -> {e["id"]}  {status}')
        pos = [r[0] for r in dst.execute(
            'SELECT part_of_speech FROM vocab_sense_part_of_speech WHERE sense_id IN '
            '(SELECT id FROM vocab_sense WHERE entry_id=?)', (e['id'],))]
        glosses = [r[0] for r in dst.execute(
            'SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id IN '
            '(SELECT id FROM vocab_sense WHERE entry_id=?)', (e['id'],))]
        print(f'    entry {e["id"]}: pos={pos} glosses={glosses}')
    if failed:
        dst.close()
        raise SystemExit(f'unreachable entries: {failed}')
    print(f'user_version: {dst.execute("PRAGMA user_version").fetchone()[0]}')
    dst.close()
    print(f'wrote {args.dst}')


def cmd_backfill(args):
    user = sqlite3.connect(args.user_db)
    dic = sqlite3.connect(args.dict_db)
    dic_cur = dic.cursor()

    manual = user.execute(
        'SELECT id, kanji_reading, kana_reading FROM vocab_deck_entry '
        'WHERE word_id IS NULL ORDER BY id').fetchall()
    print(f'manual entries (word_id IS NULL): {len(manual)}')
    if not manual:
        print('nothing to do')
        user.close()
        dic.close()
        return

    resolved, unresolvable, ambiguous = {}, [], []
    for entry_id, kanji, kana in manual:
        matches = resolve_entry(dic_cur, kanji, kana)
        if not matches:
            unresolvable.append((entry_id, kanji, kana))
        else:
            resolved[entry_id] = matches[0]
            if len(matches) > 1:
                ambiguous.append((entry_id, kanji, kana, matches))

    if unresolvable:
        print('\nUNRESOLVABLE — aborting, nothing written:')
        for entry_id, kanji, kana in unresolvable:
            print(f'  deck entry {entry_id}: {kanji} / {kana}')
        print('add a dictionary entry for them first (add-words), then '
              're-run')
        user.close()
        dic.close()
        sys.exit(1)

    for entry_id, kanji, kana, matches in ambiguous:
        print(f'note: deck entry {entry_id} ({kanji} / {kana}) matches '
              f'{len(matches)} entries {matches} — picked smallest')

    if not args.apply:
        print('\nDRY RUN (use --apply to write):')
        for entry_id, kanji, kana in manual:
            print(f'  {entry_id:>5}  {(kanji or "-"):<12} {kana:<16} -> {resolved[entry_id]}')
        user.close()
        dic.close()
        return

    user.execute('BEGIN')
    for entry_id, word_id in resolved.items():
        user.execute(
            'UPDATE vocab_deck_entry SET word_id = ? '
            'WHERE id = ? AND word_id IS NULL', (word_id, entry_id))
    user.execute('COMMIT')

    remaining = user.execute(
        'SELECT COUNT(*) FROM vocab_deck_entry WHERE word_id IS NULL').fetchone()[0]
    entry_ids = {row[0] for row in dic.execute('SELECT id FROM vocab_entry')}
    dangling = [row for row in user.execute(
        'SELECT id, kanji_reading, kana_reading, word_id FROM vocab_deck_entry '
        'WHERE word_id IS NOT NULL') if row[3] not in entry_ids]
    print(f'\nbackfilled: {len(resolved)} entries')
    for entry_id, kanji, kana in manual:
        print(f'  {entry_id:>5}  {(kanji or "-"):<12} {kana:<16} -> {resolved[entry_id]}')
    print(f'remaining NULL word_id: {remaining}')
    print(f'dangling word_ids (whole deck): {len(dangling)}')
    if remaining or dangling:
        user.close()
        dic.close()
        raise SystemExit('VERIFICATION FAILED')
    user.close()
    dic.close()
    print(f'OK: {args.user_db}')


def cmd_remap(args):
    user = sqlite3.connect(args.user_db)
    dic = sqlite3.connect(args.dict_db)
    dic_cur = dic.cursor()

    # optional split spec: remap a merged entry's card to its own new part, not the smallest reading match (often a different word)
    split_parts = {}
    if args.spec:
        for s in json.load(open(args.spec, encoding='utf-8')):
            split_parts[s['entry_id']] = [p['new_id'] for p in s['parts']]

    entry_ids = {row[0] for row in dic.execute('SELECT id FROM vocab_entry')}
    stale = [row for row in user.execute(
        'SELECT id, kanji_reading, kana_reading, word_id FROM vocab_deck_entry '
        'WHERE word_id IS NOT NULL ORDER BY id') if row[3] not in entry_ids]
    print(f'stale word_ids (pointing outside the dictionary): {len(stale)}')
    if not stale:
        print('nothing to do')
        user.close()
        dic.close()
        return

    resolved, unresolvable, ambiguous = {}, [], []
    for entry_id, kanji, kana, old in stale:
        matches = resolve_entry(dic_cur, kanji, kana)
        if old in split_parts:
            part_ids = set(split_parts[old])
            in_split = [m for m in matches if m in part_ids]
            if in_split:
                resolved[entry_id] = (old, min(in_split))
                continue
        if not matches:
            unresolvable.append((entry_id, kanji, kana, old))
        else:
            resolved[entry_id] = (old, matches[0])
            if len(matches) > 1:
                ambiguous.append((entry_id, kanji, kana, matches))

    if unresolvable:
        print('\nUNRESOLVABLE — aborting, nothing written:')
        for entry_id, kanji, kana, old in unresolvable:
            print(f'  deck entry {entry_id}: {kanji} / {kana} (was {old})')
        print('the readings no longer resolve to any entry — check the '
              'dictionary, then re-run')
        user.close()
        dic.close()
        sys.exit(1)

    for entry_id, kanji, kana, matches in ambiguous:
        print(f'note: deck entry {entry_id} ({kanji} / {kana}) matches '
              f'{len(matches)} entries {matches} — picked smallest')

    if not args.apply:
        print('\nDRY RUN (use --apply to write):')
        for entry_id, kanji, kana, old in stale:
            new = resolved[entry_id][1]
            print(f'  {entry_id:>5}  {(kanji or "-"):<12} {kana:<16} '
                  f'{old} -> {new}')
        user.close()
        dic.close()
        return

    user.execute('BEGIN')
    for entry_id, (old, new) in resolved.items():
        user.execute(
            'UPDATE vocab_deck_entry SET word_id = ? '
            'WHERE id = ? AND word_id = ?', (new, entry_id, old))
    user.execute('COMMIT')

    dangling = [row for row in user.execute(
        'SELECT id, kanji_reading, kana_reading, word_id FROM vocab_deck_entry '
        'WHERE word_id IS NOT NULL') if row[3] not in entry_ids]
    print(f'\nremapped: {len(resolved)} entries')
    for entry_id, (old, new) in resolved.items():
        print(f'  {entry_id:>5}  {old} -> {new}')
    print(f'dangling word_ids remaining: {len(dangling)}')
    if dangling:
        user.close()
        dic.close()
        raise SystemExit('VERIFICATION FAILED')
    user.close()
    dic.close()
    print(f'OK: {args.user_db}')


# --------------------------------------------------------------------------


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[1],
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest='cmd', required=True)

    p = sub.add_parser('add-words', help='merge hand-crafted dict entries into a new version')
    p.add_argument('src', help='source asset')
    p.add_argument('entries', help='entries JSON')
    p.add_argument('dst', help='destination asset')
    p.add_argument('version', type=int, help='new user_version')

    p = sub.add_parser('backfill-word-ids', help='resolve manual deck entries (dry-run by default)')
    p.add_argument('user_db')
    p.add_argument('dict_db')
    p.add_argument('--apply', action='store_true')

    p = sub.add_parser('remap-word-ids', help='re-resolve stale deck word_ids (dry-run by default)')
    p.add_argument('user_db')
    p.add_argument('dict_db')
    p.add_argument('--spec', help='split spec (old entry -> new words); a card from '
                   'a split entry lands on its own word, not the smallest reading match')
    p.add_argument('--apply', action='store_true')

    args = ap.parse_args()
    {'add-words': cmd_add_words, 'backfill-word-ids': cmd_backfill,
     'remap-word-ids': cmd_remap}[args.cmd](args)


if __name__ == '__main__':
    main()

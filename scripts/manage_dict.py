#!/usr/bin/env python3
"""
Manage manual deck words.

Commands:
  backfill-word-ids USER_DB DICT_DB [--apply]
      Resolves word_id IS NULL on manual deck entries (reading-pair
      resolution, smallest entry wins) so manual words become first-class
      dictionary words — the only way manual words get example sentences.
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
  1. Add the entry as rows in data/dict/ (vocab_entry, elements, sense,
     gloss; entry ids in the reserved range 9000000-9999999, which real
     dictionary ids never reach).
  2. scripts/build_asset.py, then backfill-word-ids USER_DB ASSET --apply.
  3. asset_check.py verify ASSET, then ship (bump AppDataDatabaseVersion).

Word IS in JMdict but missing from the dictionary: parse it out of a JMdict
dump into data/dict/ rows by hand (the bulk JMdict parser was removed as
obsolete tooling).
"""
import argparse
import json
import os
import sqlite3
import sys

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
        print('add dictionary entries for them in data/dict/ first, rebuild '
              'the asset, then re-run')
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
    {'backfill-word-ids': cmd_backfill,
     'remap-word-ids': cmd_remap}[args.cmd](args)


if __name__ == '__main__':
    main()

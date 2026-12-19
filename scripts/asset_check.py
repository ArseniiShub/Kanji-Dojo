#!/usr/bin/env python3
"""
Inspect a Kanji Dojo data asset: counts, integrity, coverage.

Commands:
  stats ASSET
      Counts, user_version, sentence id range, file size.

  verify ASSET [--deck-db DB] [--full]
      Integrity, structure and coverage check. Fails on: corruption, dangling
      vocab_word_example rows, letter_vocab_example rows pointing at missing
      dictionary entries (crash the practice queue otherwise), deck words
      with zero frozen example sentences.
      --full additionally sweeps every sentence: t-concat mismatches and
      empty translations are reported, never fatal — the renderer draws the
      sentence from the furigana JSON alone, so drift cannot break display.

  gap-report ASSET DECK_DB OUT.json
      Writes the deck words that have no example sentence to OUT.json (schema:
      surface, word_id, deck, reading, pron, senses[{pos, glosses}]).
"""
import argparse
import json
import os
import re
import sqlite3

DEFAULT_DATA_DIR = os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', 'data'
)


def app_data_version():
    path = os.path.join(
        os.path.dirname(os.path.abspath(__file__)), '..',
        'buildSrc', 'src', 'main', 'kotlin', 'AppAssets.kt',
    )
    match = re.search(
        r'APP_DATA_DATABASE_VERSION\s*=\s*(\d+)',
        open(path, encoding='utf-8').read(),
    )
    assert match, 'APP_DATA_DATABASE_VERSION not found in AppAssets.kt'
    return int(match.group(1))

# ----------------------------------------------------------------------
def frozen_count(con, wid):
    """Frozen example-sentence count for one dictionary entry
    (vocab_word_example)."""
    return con.execute('SELECT COUNT(*) FROM vocab_word_example '
                       'WHERE entry_id=?', (wid,)).fetchone()[0]


def iter_deck_words(deck_db, con):
    """Yield (surface, word_id, deck_title, pron) for deck entries with word_id."""
    ud = sqlite3.connect(deck_db)
    titles = {row[0]: row[1] for row in ud.execute('SELECT id, title FROM vocab_deck')}
    for deck_id, kanji, kana, wid in ud.execute(
            'SELECT deck_id, kanji_reading, kana_reading, word_id FROM vocab_deck_entry '
            'WHERE word_id IS NOT NULL'):
        surface = kanji or kana
        yield surface, wid, titles.get(deck_id, str(deck_id)), kana
    ud.close()


def entry_senses(con, wid):
    senses = []
    for (sense_id,) in con.execute('SELECT id FROM vocab_sense WHERE entry_id=?', (wid,)):
        pos = [r[0] for r in con.execute(
            'SELECT part_of_speech FROM vocab_sense_part_of_speech WHERE sense_id=?',
            (sense_id,))]
        glosses = [r[0] for r in con.execute(
            'SELECT gloss_text FROM vocab_sense_gloss WHERE sense_id=?', (sense_id,))]
        senses.append({'pos': pos[0] if len(pos) == 1 else pos, 'glosses': glosses})
    return senses


def cmd_stats(args):
    con = sqlite3.connect(args.asset)
    c = con.cursor()
    uv = c.execute('PRAGMA user_version').fetchone()[0]
    print(f'{args.asset}')
    print(f'  user_version: {uv}')
    for table in ('sentence', 'vocab_entry', 'vocab_kanji_element',
                  'vocab_kana_element', 'vocab_sense', 'vocab_sense_gloss',
                  'vocab_furigana', 'vocab_word_example'):
        try:
            n = c.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0]
            print(f'  {table}: {n:,}')
        except sqlite3.OperationalError:
            pass
    rng = c.execute('SELECT MIN(id), MAX(id) FROM sentence').fetchone()
    print(f'  sentence id range: {rng[0]:,} .. {rng[1]:,}')
    print(f'  file size: {os.path.getsize(args.asset) / 1e6:.1f} MB')
    con.close()


def cmd_verify(args):
    con = sqlite3.connect(args.asset)
    c = con.cursor()
    ic = c.execute('PRAGMA integrity_check').fetchone()[0]
    assert ic == 'ok', f'integrity_check: {ic}'
    uv = c.execute('PRAGMA user_version').fetchone()[0]
    expected = app_data_version()
    assert uv == expected, f'asset user_version {uv} != AppAssets constant {expected}'
    print(f'integrity: ok, user_version: {uv}')
    n_s = c.execute('SELECT COUNT(*) FROM sentence').fetchone()[0]
    print(f'sentences: {n_s:,}')

    # letter_vocab_example feeds the practice queue's example list; a row whose
    # entry_id has no entry/sense crashes getWordExamples (NoSuchElementException)
    # and with it the whole practice scope — fail closed on any such row.
    orphan_ex = c.execute(
        'SELECT COUNT(*) FROM letter_vocab_example e WHERE NOT EXISTS '
        '(SELECT 1 FROM vocab_sense s WHERE s.entry_id = e.entry_id)').fetchone()[0]
    assert orphan_ex == 0, (
        f'{orphan_ex} letter_vocab_example rows reference entries without senses')
    print('letter_vocab_example references: ok')

    # vocab_word_example feeds the word-info example list; dangling ids would
    # silently drop rows or crash the join — fail closed on any.
    dangling_we = c.execute(
        'SELECT COUNT(*) FROM vocab_word_example WHERE sentence_id NOT IN '
        '(SELECT id FROM sentence) OR entry_id NOT IN '
        '(SELECT id FROM vocab_entry)').fetchone()[0]
    assert dangling_we == 0, f'{dangling_we} dangling vocab_word_example rows'
    print('vocab_word_example references: ok')

    # similarity overlay (data/dict/similar_sense.sql + sense_note.sql):
    # edges must be normalized (a<b), reference real senses of DIFFERENT
    # entries (same-entry spellings are restriction territory, never
    # similarity), and every note must reference a real sense.
    n_edges = c.execute('SELECT COUNT(*) FROM similar_sense').fetchone()[0]
    n_notes = c.execute('SELECT COUNT(*) FROM sense_note').fetchone()[0]
    bad_edges = c.execute(
        'SELECT COUNT(*) FROM similar_sense s WHERE s.a_sense_id >= s.b_sense_id '
        'OR NOT EXISTS (SELECT 1 FROM vocab_sense v WHERE v.id = s.a_sense_id) '
        'OR NOT EXISTS (SELECT 1 FROM vocab_sense v WHERE v.id = s.b_sense_id) '
        'OR EXISTS (SELECT 1 FROM vocab_sense va, vocab_sense vb '
        '           WHERE va.id = s.a_sense_id AND vb.id = s.b_sense_id '
        '           AND va.entry_id = vb.entry_id)').fetchone()[0]
    assert bad_edges == 0, f'{bad_edges} invalid similar_sense edges'
    bad_notes = c.execute(
        'SELECT COUNT(*) FROM sense_note n WHERE NOT EXISTS '
        '(SELECT 1 FROM vocab_sense v WHERE v.id = n.sense_id)').fetchone()[0]
    assert bad_notes == 0, f'{bad_notes} sense_note rows reference missing senses'
    print(f'similarity: {n_edges} edges, {n_notes} notes — ok')

    if args.full:
        bad, empty_tr = 0, 0
        for s, tr, fu in c.execute(
                'SELECT sentence, translation, furigana FROM sentence'):
            if ''.join(seg[0] for seg in json.loads(fu)) != s:
                bad += 1
            if not tr.strip():
                empty_tr += 1
        print(f'full sweep: t-concat mismatches {bad} (report-only), '
              f'empty translations {empty_tr}')

    # coverage: every deck word with a word_id must have >= 1 sentence
    gaps = []
    nulls = 0
    ud = sqlite3.connect(args.deck_db)
    nulls = ud.execute('SELECT COUNT(*) FROM vocab_deck_entry '
                       'WHERE word_id IS NULL').fetchone()[0]
    ud.close()
    for surface, wid, _title, _pron in iter_deck_words(args.deck_db, con):
        if frozen_count(con, wid) == 0:
            gaps.append((surface, wid))
    if nulls:
        print(f'note: {nulls} manual deck entries have NULL word_id — '
              'run backfill-word-ids to make them first-class')
    assert not gaps, (f'{len(gaps)} deck words without any sentence: {gaps[:10]} — '
                      'run gap-report, then add rows in data/dict/')
    print(f'coverage: all deck words have >= 1 example sentence')
    con.close()
    print('VERIFY PASSED')


def cmd_gap_report(args):
    con = sqlite3.connect(args.asset)
    gaps = []
    covered = 0
    for surface, wid, title, pron in iter_deck_words(args.deck_db, con):
        if frozen_count(con, wid) > 0:
            covered += 1
            continue
        gaps.append({'surface': surface, 'word_id': wid, 'deck': title,
                     'reading': surface, 'pron': pron,
                     'senses': entry_senses(con, wid)})
    con.close()
    with open(args.out, 'w', encoding='utf-8') as fh:
        json.dump(gaps, fh, ensure_ascii=False, indent=1)
    print(f'covered: {covered}, gaps: {len(gaps)} -> {args.out}')
    for g in gaps[:20]:
        print(f'  {g["surface"]} ({g["pron"]}) [{g["deck"]}] '
              f'{g["senses"][0]["glosses"] if g["senses"] else "?"}')
    if len(gaps) > 20:
        print(f'  ... and {len(gaps) - 20} more')


# --------------------------------------------------------------------------
# backfill-word-ids (from backfill_manual_word_ids.py): resolves manual deck
# entries the way the app's info screen does (InfoLoadVocabStateUseCase ->
# getWord -> getDetailedWordInternal reading pairs)
# --------------------------------------------------------------------------


def main():
    ap = argparse.ArgumentParser(description=__doc__.split('\n')[1],
                                 formatter_class=argparse.RawDescriptionHelpFormatter)
    sub = ap.add_subparsers(dest='cmd', required=True)

    p = sub.add_parser('stats', help='counts, user_version, size')
    p.add_argument('asset')

    p = sub.add_parser('verify', help='integrity + structure + coverage check')
    p.add_argument('asset')
    p.add_argument('--deck-db', default=os.path.join(DEFAULT_DATA_DIR, 'user_data_prefill.db'))
    p.add_argument('--full', action='store_true',
                   help='also sweep every sentence (furigana t-concat, translations)')

    p = sub.add_parser('gap-report', help='deck words with zero sentences -> JSON worklist')
    p.add_argument('asset')
    p.add_argument('deck_db')
    p.add_argument('out')

    args = ap.parse_args()
    {'stats': cmd_stats, 'verify': cmd_verify, 'gap-report': cmd_gap_report}[args.cmd](args)


if __name__ == '__main__':
    main()

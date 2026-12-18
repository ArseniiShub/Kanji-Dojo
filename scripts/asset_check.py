#!/usr/bin/env python3
"""
Inspect a Kanji Dojo data asset: counts, integrity, coverage.

Commands:
  stats ASSET
      Counts, user_version, sentence id range, file size.

  verify ASSET [--deck-db DB] [--full]
      Integrity, structure and coverage check. Fails on: corruption, dangling
      sentence_word rows, letter_vocab_example rows pointing at missing
      dictionary entries (crash the practice queue otherwise), deck words with
      zero example sentences (the app's LEMMA -> CURATED -> SURFACE policy,
      see VocabExampleSentences.kt).
      --full additionally sweeps every sentence: furigana t-concat must equal
      the sentence text (fatal); empty translations / out-of-range scores are
      reported only.

  gap-report ASSET DECK_DB OUT.json
      Writes the deck words that have no example sentence to OUT.json (schema:
      surface, word_id, deck, reading, pron, senses[{pos, glosses}]).
"""
import argparse
import json
import os
import sqlite3

DEFAULT_DATA_DIR = os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', 'data'
)

# ----------------------------------------------------------------------
def deck_word_counts(con, wid, surface):
    """(lemma, curated, surface) sentence counts for one dictionary word —
    the app's LEMMA -> CURATED -> SURFACE tiers (VocabExampleSentences.kt)."""
    lemma = con.execute('SELECT COUNT(*) FROM sentence WHERE tatoeba_id IN '
                        '(SELECT tatoeba_id FROM sentence_word WHERE entry_id=?)',
                        (wid,)).fetchone()[0]
    curated = con.execute('SELECT COUNT(*) FROM sentence WHERE tatoeba_id IN '
                          '(SELECT tatoeba_id FROM vocab_sense_example WHERE sense_id IN '
                          '(SELECT id FROM vocab_sense WHERE entry_id=?))',
                          (wid,)).fetchone()[0]
    surface = con.execute('SELECT COUNT(*) FROM sentence WHERE sentence LIKE ?',
                          ('%' + surface + '%',)).fetchone()[0]
    return lemma, curated, surface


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
    for table in ('sentence', 'sentence_word', 'vocab_entry', 'vocab_kanji_element',
                  'vocab_kana_element', 'vocab_sense', 'vocab_sense_gloss',
                  'vocab_furigana', 'vocab_sense_example'):
        try:
            n = c.execute(f'SELECT COUNT(*) FROM {table}').fetchone()[0]
            print(f'  {table}: {n:,}')
        except sqlite3.OperationalError:
            pass
    rng = c.execute('SELECT MIN(tatoeba_id), MAX(tatoeba_id) FROM sentence').fetchone()
    print(f'  sentence id range: {rng[0]:,} .. {rng[1]:,}')
    print(f'  file size: {os.path.getsize(args.asset) / 1e6:.1f} MB')
    con.close()


def cmd_verify(args):
    con = sqlite3.connect(args.asset)
    c = con.cursor()
    ic = c.execute('PRAGMA integrity_check').fetchone()[0]
    assert ic == 'ok', f'integrity_check: {ic}'
    print(f'integrity: ok, user_version: {c.execute("PRAGMA user_version").fetchone()[0]}')
    n_s = c.execute('SELECT COUNT(*) FROM sentence').fetchone()[0]
    n_w = c.execute('SELECT COUNT(*) FROM sentence_word').fetchone()[0]
    print(f'sentences: {n_s:,}, sentence_word rows: {n_w:,}')

    dangling = c.execute(
        'SELECT COUNT(*) FROM sentence_word WHERE tatoeba_id NOT IN '
        '(SELECT tatoeba_id FROM sentence)').fetchone()[0]
    assert dangling == 0, f'{dangling} dangling sentence_word rows'
    dangling_ex = c.execute(
        'SELECT COUNT(*) FROM vocab_sense_example WHERE tatoeba_id NOT IN '
        '(SELECT tatoeba_id FROM sentence)').fetchone()[0]
    print(f'dangling sentence_word: 0; dangling vocab_sense_example: {dangling_ex} '
          '(upstream leftovers, informational)')

    # letter_vocab_example feeds the practice queue's example list; a row whose
    # vocab_id has no entry/sense crashes getWordExamples (NoSuchElementException)
    # and with it the whole practice scope — fail closed on any such row.
    orphan_ex = c.execute(
        'SELECT COUNT(*) FROM letter_vocab_example e WHERE NOT EXISTS '
        '(SELECT 1 FROM vocab_sense s WHERE s.entry_id = e.vocab_id)').fetchone()[0]
    assert orphan_ex == 0, (
        f'{orphan_ex} letter_vocab_example rows reference entries without senses')
    print('letter_vocab_example references: ok')

    # similarity overlay (curation/similarity_data.sql, merged at build time):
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
        bad, empty_tr, bad_score = 0, 0, 0
        for tid, s, tr, sc, fu in c.execute(
                'SELECT tatoeba_id, sentence, translation, score, furigana FROM sentence'):
            if ''.join(it['t'] for it in json.loads(fu)) != s:
                bad += 1
                if bad <= 5:
                    print(f'  T-CONCAT MISMATCH tid={tid}: {s!r}')
            if not tr.strip():
                empty_tr += 1
            if not (1.0 <= sc <= 6.0):
                bad_score += 1
        assert bad == 0, f'{bad} furigana t-concat mismatches'
        print(f'full sweep: t-concat mismatches 0, empty translations {empty_tr}, '
              f'out-of-range scores {bad_score}')

    # coverage: every deck word with a word_id must have >= 1 sentence
    gaps = []
    nulls = 0
    ud = sqlite3.connect(args.deck_db)
    nulls = ud.execute('SELECT COUNT(*) FROM vocab_deck_entry '
                       'WHERE word_id IS NULL').fetchone()[0]
    ud.close()
    for surface, wid, _title, _pron in iter_deck_words(args.deck_db, con):
        lemma, curated, surf = deck_word_counts(con, wid, surface)
        if lemma == 0 and curated == 0 and surf == 0:
            gaps.append((surface, wid))
    if nulls:
        print(f'note: {nulls} manual deck entries have NULL word_id — '
              'run backfill-word-ids to make them first-class')
    assert not gaps, (f'{len(gaps)} deck words without any sentence: {gaps[:10]} — '
                      'run gap-report + add-sentences')
    print(f'coverage: all deck words have >= 1 example sentence')
    con.close()
    print('VERIFY PASSED')


def cmd_gap_report(args):
    con = sqlite3.connect(args.asset)
    gaps = []
    covered = 0
    for surface, wid, title, pron in iter_deck_words(args.deck_db, con):
        lemma, curated, surf = deck_word_counts(con, wid, surface)
        if lemma + curated + surf > 0:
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
                   help='also sweep every sentence (furigana t-concat, translations, scores)')

    p = sub.add_parser('gap-report', help='deck words with zero sentences -> JSON worklist')
    p.add_argument('asset')
    p.add_argument('deck_db')
    p.add_argument('out')

    args = ap.parse_args()
    {'stats': cmd_stats, 'verify': cmd_verify, 'gap-report': cmd_gap_report}[args.cmd](args)


if __name__ == '__main__':
    main()
